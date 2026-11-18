package com.arrl.radiocraft.common.radio;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.radio.antenna.AntennaVoicePacket;
import com.arrl.radiocraft.common.radio.voice.LinkAudio;
import com.arrl.radiocraft.common.radio.voice.RadioVoiceProcessor;
import com.arrl.radiocraft.common.radio.voice.RadiocraftVoicePlugin;
import com.arrl.radiocraft.common.radio.voice.SpeakerKind;
import com.arrl.radiocraft.common.radio.voice.SquelchTail;
import com.arrl.radiocraft.common.radio.voice.VoiceMix;
import com.arrl.radiocraft.common.radio.voice.VoiceAudience;
import com.arrl.radiocraft.compat.sable.Sublevels;
import de.maxhenkel.voicechat.api.ServerLevel;
import de.maxhenkel.voicechat.api.audiochannel.AudioChannel;
import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * {@link BEVoiceReceiver} is used for interacting with the Simple Voice Chat API to send sound packets being received by a Radio.
 * PCM audio gets re-encoded here and sent on an {@link AudioChannel}.
 * <p>
 * The radio plays through its own speaker, or a better one touching it ({@link #setSpeaker}), and also through every
 * wired speaker on its wire ({@link #setWiredSpeakers}): each of those is its own channel where the speaker stands,
 * with its own processor (filters carry state) and Opus encoder (so the streams do not share encoder state).
 * <p>
 * A radio computer driving the radio with RIGCTL in REMOTE audio plays it too ({@link #setRemoteSpeakers}, 2026-11-09):
 * the computer is one more wired speaker of the radio, wherever the computer stands, with what its link to the rig
 * does to the audio ({@link LinkAudio}: clean over data wire, delayed and rough over microwave).
 * <p>
 * Stations heard at the same time are mixed into one stream ({@link VoiceMix}): SSB adds them up, FM captures the
 * stronger. Everything here runs under this receiver's lock: voice arrives on the voice chat thread, and parrot echoes
 * and the squelch tail on the game thread.
 */
public class BEVoiceReceiver implements IVoiceReceiver {

	private LocationalAudioChannel receiveChannel = null;
	// Where the radio's Sable ship stands (GROUND when it is not on one): set by the game thread each tick, read here.
	private volatile Sublevels.Frame frame = Sublevels.Frame.GROUND;
	private final int x;
	private final int y;
	private final int z;

	private boolean isReceiving;
	private final VoiceMix.Aligner aligner = new VoiceMix.Aligner();
	private final VoiceMix.Renderer renderer = new VoiceMix.Renderer();
	private OpusEncoder encoder; // This receiver's own: an encoder per talker would be shared by every radio hearing them.
	private static boolean warnedNoApi = false;
	/** How far the radio's own speaker is heard. */
	private static final float OWN_DISTANCE = 16.0F;

	/** A wired speaker this radio plays through. */
	public record WiredSpeaker(BlockPos pos, SpeakerKind kind) {}

	private volatile SpeakerKind speaker = SpeakerKind.BUILT_IN; // Set on the game thread, read on the voice thread.
	private volatile List<WiredSpeaker> wiredSpeakers = List.of();
	// Voice thread only: the channel, processor and encoder of each wired speaker, kept while it stays wired.
	private final Map<WiredSpeaker, SpeakerOutput> outputs = new HashMap<>();
	private final SquelchTail tail = new SquelchTail();
	private List<WiredSpeaker> outputsFor = List.of();

	/**
	 * A radio computer playing this radio (RIGCTL remote audio, 2026-11-09): one of the computer's speakers (or the
	 * computer itself), and what the link between the computer and the rig does to the audio.
	 */
	public record RemoteSpeaker(WiredSpeaker speaker, LinkAudio.Impairment impairment) {}

	private volatile List<RemoteSpeaker> remoteSpeakers = List.of();
	// Under this receiver's lock: each remote speaker's channel, processor, encoder and link line.
	private final Map<RemoteSpeaker, SpeakerOutput> remoteOutputs = new HashMap<>();
	private List<RemoteSpeaker> remoteFor = List.of();

	/**
	 * Where a receiver with no speaker of its own sends what it plays (the Real-World Interface's sound card): each
	 * mixed 20 ms frame, on the thread that received it. Needs no voice chat server.
	 */
	@FunctionalInterface
	public interface Tap {
		void frame(short[] pcm);
	}

	@org.jetbrains.annotations.Nullable
	private volatile Tap tap = null;
	// The tap's own mix (its processors carry state), under this receiver's lock.
	private final VoiceMix.Aligner tapAligner = new VoiceMix.Aligner();
	private final VoiceMix.Renderer tapRenderer = new VoiceMix.Renderer();

	/** Sends what this receiver plays to {@code tap} instead of a speaker; null puts the speaker back. */
	public void setTap(@org.jetbrains.annotations.Nullable Tap tap) {
		this.tap = tap;
	}

	public BEVoiceReceiver(int x, int y, int z) {
		this(x, y, z, false);
	}

	public BEVoiceReceiver(int x, int y, int z, boolean isReceiving) {
		this.isReceiving = isReceiving;
		this.x = x;
		this.y = y;
		this.z = z;
	}

	public void openChannel(ServerLevel level) {
		receiveChannel = RadiocraftVoicePlugin.API.createLocationalAudioChannel(UUID.randomUUID(), level, RadiocraftVoicePlugin.API.createPosition(x, y, z));
		if(receiveChannel != null)
			receiveChannel.setDistance(OWN_DISTANCE);
	}

	/** Where the radio's Sable ship stands this tick ({@link Sublevels.Frame#GROUND} off a ship). Game thread. */
	public void setFrame(Sublevels.Frame frame) {
		this.frame = frame;
	}

	/** Moves {@code channel} to where {@code local} (a point in the radio's own block grid) really is, on a ship. */
	static void follow(@org.jetbrains.annotations.Nullable LocationalAudioChannel channel, Sublevels.Frame frame, double x, double y, double z) {
		if(channel == null || frame.isGround())
			return;
		Vec3 at = frame.apply(new Vec3(x, y, z));
		channel.updateLocation(RadiocraftVoicePlugin.API.createPosition(at.x, at.y, at.z));
	}

	/** What the radio itself plays through: its own speaker, or a desk or premium speaker touching it. */
	/** A table radio's BASS and TREBLE (2026-11-13), -1 to 1, 0 flat; set on the game thread, read on the voice thread. */
	private volatile double toneBass = 0.0D, toneTreble = 0.0D;
	/** Their filter, made the first time they are off flat; under this receiver's lock. */
	private com.arrl.radiocraft.common.radio.voice.ToneControl tone;

	/** Sets BASS and TREBLE for the radio's own speaker (the FM broadcast receiver's knobs). */
	public void setTone(double bass, double treble) {
		toneBass = bass;
		toneTreble = treble;
	}

	/** {@code pcm} through the tone knobs, holding the lock. */
	private short[] toned(short[] pcm) {
		double bass = toneBass, treble = toneTreble;
		if(tone == null) {
			if(Math.abs(bass) < 1e-3 && Math.abs(treble) < 1e-3)
				return pcm;
			tone = new com.arrl.radiocraft.common.radio.voice.ToneControl(48000);
		}
		tone.set(bass, treble);
		return tone.process(pcm);
	}

	public void setSpeaker(SpeakerKind kind) {
		speaker = kind;
	}

	public SpeakerKind getSpeaker() {
		return speaker;
	}

	/** The wired speakers on the radio's wire; game thread. */
	public void setWiredSpeakers(List<WiredSpeaker> speakers) {
		if(!speakers.equals(wiredSpeakers))
			wiredSpeakers = List.copyOf(speakers);
	}

	public List<WiredSpeaker> getWiredSpeakers() {
		return wiredSpeakers;
	}

	/** The radio computers playing this radio remotely (RIGCTL REMOTE audio); game thread. */
	public void setRemoteSpeakers(List<RemoteSpeaker> speakers) {
		if(!speakers.equals(remoteSpeakers))
			remoteSpeakers = List.copyOf(speakers);
	}

	public List<RemoteSpeaker> getRemoteSpeakers() {
		return remoteSpeakers;
	}

	/**
	 * Sends what waits on the remote speakers' links once its delay is up (between voice frames, so the end of an
	 * over is not held until the next one). Game thread, once a tick; nothing to do costs one volatile read.
	 */
	public void tickRemote() {
		if(remoteSpeakers.isEmpty() || RadiocraftVoicePlugin.API == null)
			return;
		long now = System.nanoTime();
		synchronized(this) {
			for(SpeakerOutput output : remoteOutputs.values())
				output.drain(now);
		}
	}

	/** Plays the packet's audio at the radio at its own strength, with no noise to sit against. */
	public void receive(AntennaVoicePacket antennaPacket) {
		receive(antennaPacket, antennaPacket.getStrength(), 0.0D);
	}

	/**
	 * Plays the packet's audio at the radio through the receiver's {@link RadioVoiceProcessor}. Does nothing when the
	 * voice chat server API is not available (no voice chat server running, e.g. a GameTest server), so the rest of the
	 * radio path can still be exercised without it.
	 *
	 * @param level Output level, see {@link com.arrl.radiocraft.common.radio.voice.ReceiverMix#voiceLevel}.
	 * @param rasp  Aurora rasp, 0 to 1.
	 */
	public void receive(AntennaVoicePacket antennaPacket, double level, double rasp) {
		receive(antennaPacket, level, rasp, 0.0D, 0.0D, 0.0D);
	}

	/**
	 * As {@link #receive(AntennaVoicePacket, double, double)}, for a signal that is off frequency or has a neighbour
	 * splattering onto it; see {@link RadioVoiceProcessor#process(short[], RadioVoiceProcessor.Settings, double, double, double, double, double)}.
	 */
	public void receive(AntennaVoicePacket antennaPacket, double level, double rasp, double pitchShiftHz, double splatter, double qrm) {
		receive(antennaPacket, level, rasp, pitchShiftHz, splatter, qrm, -1.0D);
	}

	/**
	 * As above, for an FM receiver when {@code fmSignal} (the signal's strength) is 0 or more: the voice stays at
	 * {@code level} and fades into static instead ({@link RadioVoiceProcessor#fmFade}).
	 */
	public void receive(AntennaVoicePacket antennaPacket, double level, double rasp, double pitchShiftHz, double splatter, double qrm, double fmSignal) {
		receive(antennaPacket, level, rasp, pitchShiftHz, splatter, qrm, fmSignal, antennaPacket.getStrength(), 0.0D);
	}

	/**
	 * As above, with how strong it counts in a mix ({@link VoiceMix.Signal#onAir}) and how strong its late sky path gets
	 * ({@link VoiceMix.Signal#multipath}).
	 */
	public void receive(AntennaVoicePacket antennaPacket, double level, double rasp, double pitchShiftHz, double splatter, double qrm, double fmSignal, double onAir, double multipath) {
		receive(antennaPacket, antennaPacket.getRawAudio(), level, rasp, pitchShiftHz, splatter, qrm, fmSignal, onAir, multipath);
	}

	/**
	 * As above, playing {@code pcm} in place of the packet's own audio: what a digital receiver made of it (decoded,
	 * scrambled without the key, or an analog receiver's buzz, see {@link com.arrl.radiocraft.common.radio.voice.DigitalVoice}).
	 */
	public void receive(AntennaVoicePacket antennaPacket, short[] pcm, double level, double rasp, double pitchShiftHz, double splatter, double qrm, double fmSignal, double onAir, double multipath) {
		receive(antennaPacket, pcm, level, rasp, pitchShiftHz, splatter, qrm, fmSignal, onAir, multipath, -1.0D);
	}

	/** As above, for an AM receiver when {@code amHiss} is 0 or more: the hiss under the voice ({@link VoiceMix.Signal#amHiss}). */
	public void receive(AntennaVoicePacket antennaPacket, short[] pcm, double level, double rasp, double pitchShiftHz, double splatter, double qrm, double fmSignal, double onAir, double multipath, double amHiss) {
		if(!isReceiving)
			return;
		Tap out = tap;
		if(out != null) {
			tapPlay(new VoiceMix.Signal(VoiceMix.key(antennaPacket.getSourcePlayer(), antennaPacket.getSource()),
					antennaPacket.getSourcePlayer(), pcm, level, rasp, pitchShiftHz, splatter, qrm, fmSignal, onAir, multipath, amHiss), out);
			return;
		}
		if(RadiocraftVoicePlugin.API == null) {
			if(!warnedNoApi) {
				warnedNoApi = true;
				Radiocraft.LOGGER.warn("Radio at {},{},{} received audio but the voice chat server API is not available; audio will not be played.", x, y, z);
			}
			return;
		}

		play(antennaPacket.getLevel(), new VoiceMix.Signal(VoiceMix.key(antennaPacket.getSourcePlayer(), antennaPacket.getSource()),
				antennaPacket.getSourcePlayer(), pcm, level, rasp, pitchShiftHz, splatter, qrm, fmSignal, onAir, multipath, amHiss));
	}

	/**
	 * Plays audio from a station that is not in the world (the weather fax coast station), keyed by {@code source},
	 * at output {@code level}.
	 */
	public void receive(net.minecraft.server.level.ServerLevel mcLevel, Object source, short[] pcm, double level) {
		if(!isReceiving)
			return;
		Tap out = tap;
		if(out != null) {
			tapPlay(new VoiceMix.Signal(VoiceMix.key(null, source), null, pcm, level, 0.0D, 0.0D, 0.0D, 0.0D, -1.0D), out);
			return;
		}
		if(RadiocraftVoicePlugin.API == null)
			return;
		play(mcLevel, new VoiceMix.Signal(VoiceMix.key(null, source), null, pcm, level, 0.0D, 0.0D, 0.0D, 0.0D, -1.0D));
	}

	private void play(net.minecraft.server.level.ServerLevel mcLevel, VoiceMix.Signal signal) {
		ServerLevel voiceLevel = RadiocraftVoicePlugin.API.fromServerLevel(mcLevel);
		RadioVoiceProcessor.Settings settings = RadioVoiceProcessor.currentSettings();
		List<WiredSpeaker> wired = wiredSpeakers;
		long now = System.nanoTime();
		var dimension = mcLevel.dimension();
		Sublevels.Frame ship = this.frame;
		synchronized(this) {
			if(receiveChannel == null)
				openChannel(voiceLevel);
			if(receiveChannel == null)
				return;
			List<VoiceMix.Signal> slot = aligner.offer(signal, now);
			if(slot.isEmpty())
				return; // Another station is leading: this frame goes out mixed with its next one.

			List<RemoteSpeaker> remote = remoteSpeakers;
			boolean routed = !remote.isEmpty(); // A computer plays it (RIGCTL REMOTE audio): the radio and its speakers are quiet.
			// Nobody near the radio: no mix, no encoding (1.14). Its encoder and processors pick up again when someone comes.
			VoiceMix.Signal loudest;
			if(!routed && VoiceAudience.heard(dimension, ship, x + 0.5D, y + 0.5D, z + 0.5D, OWN_DISTANCE)) {
				VoiceMix.Mixed mixed = renderer.render(slot, speaker.apply(settings), 1.0D, now);
				follow(receiveChannel, ship, x, y, z);
				receiveChannel.send(encoder().encode(toned(mixed.pcm())));
				loudest = mixed.loudest();
			}
			else
				loudest = java.util.Collections.max(slot, java.util.Comparator.comparingDouble(VoiceMix.Signal::strength));
			if(loudest.fm()) // The squelch tail still follows, for the speakers and computers that are heard.
				tail.heard(loudest.fmSignal(), loudest.level(), loudest.source(), now);

			syncOutputs(wired);
			if(!routed)
				for(WiredSpeaker target : wired) {
					BlockPos at = target.pos();
					if(!VoiceAudience.heard(dimension, ship, at.getX() + 0.5D, at.getY() + 0.5D, at.getZ() + 0.5D, target.kind().distance))
						continue;
					SpeakerOutput output = outputs.computeIfAbsent(target, t -> new SpeakerOutput(voiceLevel, t));
					output.play(slot, target.kind().apply(settings), target.kind().loudness, ship, now);
				}
			syncRemote(remote);
			for(RemoteSpeaker target : remote) { // A computer elsewhere: not on this radio's ship.
				SpeakerOutput output = remoteOutputs.computeIfAbsent(target, t -> new SpeakerOutput(voiceLevel, t.speaker(),
						t.impairment().clean() ? null : new LinkAudio.Line(t.impairment())));
				BlockPos at = target.speaker().pos();
				if(VoiceAudience.heard(dimension, Sublevels.Frame.GROUND, at.getX() + 0.5D, at.getY() + 0.5D, at.getZ() + 0.5D, target.speaker().kind().distance))
					output.play(slot, target.speaker().kind().apply(settings), target.speaker().kind().loudness, Sublevels.Frame.GROUND, now);
				else
					output.drain(now); // Whatever was already on the link still comes out.
			}
		}
	}

	/** Mixes {@code signal} as the speaker would and hands the frame to the tap. */
	private void tapPlay(VoiceMix.Signal signal, Tap out) {
		RadioVoiceProcessor.Settings settings = RadioVoiceProcessor.currentSettings();
		long now = System.nanoTime();
		short[] pcm;
		synchronized(this) {
			List<VoiceMix.Signal> slot = tapAligner.offer(signal, now);
			if(slot.isEmpty())
				return;
			pcm = tapRenderer.render(slot, settings, 1.0D, now).pcm();
		}
		out.frame(pcm);
	}

	private OpusEncoder encoder() {
		if(encoder == null)
			encoder = RadiocraftVoicePlugin.API.createEncoder();
		return encoder;
	}

	/** Lets go of the encoders; the receiver makes new ones if it plays again. */
	public synchronized void close() {
		if(encoder != null) {
			encoder.close();
			encoder = null;
		}
		outputs.values().forEach(SpeakerOutput::close);
		outputs.clear();
		outputsFor = List.of();
		remoteOutputs.values().forEach(SpeakerOutput::close);
		remoteOutputs.clear();
		remoteFor = List.of();
	}

	/**
	 * Plays this tick's share of an FM squelch tail, once a signal the radio was playing has dropped
	 * ({@link SquelchTail}): through the radio's speaker and every wired speaker. Game thread, once a tick.
	 */
	public void tickSquelchTail(long gameTime) {
		List<short[]> frames = tail.drain(System.nanoTime(), gameTime % 2 == 0 ? 3 : 2); // 2.5 frames of 20 ms a tick.
		if(frames.isEmpty() || receiveChannel == null || RadiocraftVoicePlugin.API == null)
			return;
		synchronized(this) {
			Sublevels.Frame ship = this.frame;
			follow(receiveChannel, ship, x, y, z);
			OpusEncoder encoder = encoder(); // Carries on from the voice.
			boolean routed = !remoteSpeakers.isEmpty(); // Played at a computer: only there.
			for(short[] frame : frames) {
				byte[] encoded = encoder.encode(frame);
				if(!routed)
					receiveChannel.send(encoded);
			}
			for(Map.Entry<WiredSpeaker, SpeakerOutput> entry : routed ? java.util.Set.<Map.Entry<WiredSpeaker, SpeakerOutput>>of() : outputs.entrySet()) {
				entry.getValue().follow(ship);
				for(short[] frame : frames)
					entry.getValue().send(scaled(frame, entry.getKey().kind().loudness));
			}
			long now = System.nanoTime();
			for(Map.Entry<RemoteSpeaker, SpeakerOutput> entry : remoteOutputs.entrySet())
				for(short[] frame : frames)
					entry.getValue().through(scaled(frame, entry.getKey().speaker().kind().loudness), now);
		}
	}

	private static short[] scaled(short[] frame, double gain) {
		short[] out = new short[frame.length];
		for(int i = 0; i < frame.length; i++)
			out[i] = (short)Math.max(-32768, Math.min(32767, Math.round(frame[i] * gain)));
		return out;
	}

	/** Lets go of the outputs of speakers no longer wired; holding the lock. */
	private void syncOutputs(List<WiredSpeaker> wired) {
		if(wired == outputsFor)
			return;
		outputsFor = wired;
		outputs.entrySet().removeIf(entry -> {
			if(wired.contains(entry.getKey()))
				return false;
			entry.getValue().close();
			return true;
		});
	}

	public boolean isReceiving() {
		return isReceiving;
	}

	public void setReceiving(boolean value) {
		isReceiving = value;
	}

	/** Lets go of the outputs of remote speakers no longer playing; holding the lock. */
	private void syncRemote(List<RemoteSpeaker> remote) {
		if(remote == remoteFor)
			return;
		remoteFor = remote;
		remoteOutputs.entrySet().removeIf(entry -> {
			if(remote.contains(entry.getKey()))
				return false;
			entry.getValue().close();
			return true;
		});
	}

	/**
	 * One wired speaker's audio: a channel where it stands, heard as far as its kind carries. A remote computer's
	 * speaker has a {@link LinkAudio.Line} its frames go through first.
	 */
	private static final class SpeakerOutput {
		private final LocationalAudioChannel channel;
		private final BlockPos pos;
		private final VoiceMix.Renderer renderer = new VoiceMix.Renderer();
		private final OpusEncoder encoder;
		@org.jetbrains.annotations.Nullable
		private final LinkAudio.Line line;
		/** A siren's echo off the land round it; null for every other speaker. */
		@org.jetbrains.annotations.Nullable
		private final com.arrl.radiocraft.common.radio.voice.SirenEcho echo;

		SpeakerOutput(ServerLevel level, WiredSpeaker speaker) {
			this(level, speaker, null);
		}

		SpeakerOutput(ServerLevel level, WiredSpeaker speaker, @org.jetbrains.annotations.Nullable LinkAudio.Line line) {
			this.line = line;
			echo = speaker.kind() == com.arrl.radiocraft.common.radio.voice.SpeakerKind.SIREN
					? new com.arrl.radiocraft.common.radio.voice.SirenEcho(48000) : null;
			pos = speaker.pos();
			channel = RadiocraftVoicePlugin.API.createLocationalAudioChannel(UUID.randomUUID(), level,
					RadiocraftVoicePlugin.API.createPosition(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D));
			if(channel != null)
				channel.setDistance(speaker.kind().distance);
			encoder = RadiocraftVoicePlugin.API.createEncoder();
		}

		/** A wired speaker rides the same ship as its radio. */
		void follow(Sublevels.Frame frame) {
			BEVoiceReceiver.follow(channel, frame, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
		}

		void play(List<VoiceMix.Signal> slot, RadioVoiceProcessor.Settings settings, double loudness, Sublevels.Frame ship, long nanos) {
			if(channel == null)
				return;
			follow(ship);
			through(renderer.render(slot, settings, loudness, nanos).pcm(), nanos);
		}

		/** Sends {@code pcm} now, or over the link: into its line, and out whatever is due. */
		void through(short[] pcm, long nanos) {
			if(line == null) {
				send(pcm);
				return;
			}
			line.offer(pcm, nanos);
			drain(nanos);
		}

		/** Sends what is due on the link. */
		void drain(long nanos) {
			if(line != null)
				for(short[] frame : line.due(nanos))
					send(frame);
		}

		/** Sends a frame as it is (the squelch tail, already at its level). */
		void send(short[] pcm) {
			if(channel != null)
				channel.send(encoder.encode(echo == null ? pcm : echo.process(pcm)));
		}

		void close() {
			encoder.close();
		}
	}
}
