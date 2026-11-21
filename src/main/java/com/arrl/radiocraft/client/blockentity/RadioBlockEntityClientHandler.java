package com.arrl.radiocraft.client.blockentity;

import com.arrl.radiocraft.common.blockentities.radio.HFRadioBlockEntity;
import com.arrl.radiocraft.common.blockentities.radio.RadioBlockEntity;
import com.arrl.radiocraft.common.sounds.RadioInterferenceHumSoundInstance;
import com.arrl.radiocraft.common.sounds.RadioMorseSoundInstance;
import com.arrl.radiocraft.common.sounds.RadioStaticSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RadioBlockEntityClientHandler {

	/**
	 * Every looping sound a loaded radio owns. Each is started once, when the radio loads, but the sound engine can drop
	 * a looping sound for good: the audio device changing (headphones, the Windows default output), a resource reload,
	 * the Voice/Speech slider touching 0, or a full channel pool. {@link #keepSoundsPlaying} starts those again.
	 */
	private static final Map<RadioBlockEntity, List<SoundInstance>> SOUNDS = new HashMap<>();

	public static void startStaticSoundInstance(RadioBlockEntity radio) {
		play(radio, new RadioStaticSoundInstance(radio));
		if(radio instanceof HFRadioBlockEntity)
			play(radio, new RadioStaticSoundInstance(radio, null, true)); // The narrow copy, for CW.
	}

	public static void startMorseSoundInstance(HFRadioBlockEntity radio) {
		play(radio, new RadioMorseSoundInstance(radio));
	}

	public static void startInterferenceHumSoundInstance(RadioBlockEntity radio) {
		play(radio, new RadioInterferenceHumSoundInstance(radio));
	}

	private static void play(RadioBlockEntity radio, SoundInstance sound) {
		SOUNDS.computeIfAbsent(radio, r -> new ArrayList<>()).add(sound);
		Minecraft mc = Minecraft.getInstance();
		if(mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(sound.getX(), sound.getY(), sound.getZ()) < HEARING_RANGE * HEARING_RANGE)
			mc.getSoundManager().play(sound); // Else started when the player comes near (keepSoundsPlaying).
	}

	/**
	 * A radio that plays static plays it through each of its wired speakers too: one loop per speaker, started when the
	 * speaker turns up and dropped when it goes.
	 */
	private static void syncSpeakerStatic(RadioBlockEntity radio, List<SoundInstance> sounds) {
		if(sounds.stream().noneMatch(sound -> sound instanceof RadioStaticSoundInstance stat && stat.getSpeaker() == null))
			return; // This radio has no static of its own.
		sounds.removeIf(sound -> sound instanceof RadioStaticSoundInstance stat && stat.getSpeaker() != null && !radio.getStaticSpeakers().contains(stat.getSpeaker()));
		for(com.arrl.radiocraft.common.radio.BEVoiceReceiver.WiredSpeaker speaker : radio.getStaticSpeakers()) // Or the computers playing it.
			for(boolean cw : radio instanceof HFRadioBlockEntity ? new boolean[] { false, true } : new boolean[] { false })
				if(sounds.stream().noneMatch(sound -> sound instanceof RadioStaticSoundInstance stat && speaker.equals(stat.getSpeaker()) && stat.isCw() == cw)) {
					RadioStaticSoundInstance sound = new RadioStaticSoundInstance(radio, speaker, cw);
					sounds.add(sound);
					Minecraft.getInstance().getSoundManager().play(sound);
				}
	}

	/** Leaving the server or world (2026-11-21): the sounds hold their radios, and through them the old level. */
	public static void clearAll() {
		SOUNDS.clear();
	}

	/** Restarts any of the radio's sounds the engine dropped, and forgets radios that are gone. */
	public static void keepSoundsPlaying(RadioBlockEntity radio) {
		Minecraft mc = Minecraft.getInstance();
		SOUNDS.keySet().removeIf(r -> r.isRemoved() || r.getLevel() != mc.level); // The sounds hold their radio, so drop them by hand.

		List<SoundInstance> sounds = SOUNDS.get(radio);
		if(sounds == null)
			return;
		syncSpeakerStatic(radio, sounds);
		// A redstone hum ends after each burst; its replacement picks a recording again.
		sounds.replaceAll(sound -> sound instanceof RadioInterferenceHumSoundInstance hum && hum.isStopped() ? new RadioInterferenceHumSoundInstance(radio) : sound);
		SoundManager soundManager = mc.getSoundManager();
		net.minecraft.world.phys.Vec3 ear = mc.gameRenderer.getMainCamera().getPosition();
		for(SoundInstance sound : sounds) {
			// Only within earshot (2026-11-21): each loop holds one of OpenAL's ~250 channels even while silent, and a
			// town of radios and speakers in loaded chunks took enough that other sounds stopped playing.
			boolean near = ear.distanceToSqr(sound.getX(), sound.getY(), sound.getZ()) < HEARING_RANGE * HEARING_RANGE;
			boolean active = soundManager.isActive(sound);
			if(near && !active)
				soundManager.play(sound);
			else if(!near && active)
				soundManager.stop(sound);
		}
	}

	/** Blocks from the player within which a radio's loops are kept playing: a loudspeaker's 64 and some. */
	private static final double HEARING_RANGE = 80.0D;

}
