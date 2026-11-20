package com.arrl.radiocraft.common.blockentities;

import com.arrl.radiocraft.CommonConfig;
import com.arrl.radiocraft.api.benetworks.BENetworkObject;
import com.arrl.radiocraft.api.capabilities.IBENetworks;
import com.arrl.radiocraft.common.be_networks.network_objects.DuplexerNetworkObject;
import com.arrl.radiocraft.common.moderation.ModerationHooks;
import net.minecraft.core.Direction;
import com.arrl.radiocraft.common.be_networks.network_objects.RadioNetworkObject;
import com.arrl.radiocraft.common.be_networks.network_objects.RepeaterNetworkObject;
import com.arrl.radiocraft.common.blockentities.radio.VHFRadioBlockEntity;
import com.arrl.radiocraft.common.init.RadiocraftBlockEntities;
import com.arrl.radiocraft.common.menus.VHFRepeaterMenu;
import com.arrl.radiocraft.common.radio.Band;
import com.arrl.radiocraft.common.radio.RepeaterRegistry;
import com.arrl.radiocraft.common.radio.antenna.AntennaVoicePacket;
import com.arrl.radiocraft.common.radio.voice.Ctcss;
import com.arrl.radiocraft.common.radio.voice.RepeaterAudio;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * A 2m FM repeater: it listens on its input (receive) frequency and puts whatever it hears back out on its output
 * (transmit) frequency, as it arrives, so handhelds that can't reach each other can talk through it. Settings, all from
 * the front panel: the two frequencies, a CTCSS access tone (only signals carrying it are repeated) and an output tone,
 * a callsign it sends in Morse every so often, the hang time it holds the transmitter up after a user lets go (ending
 * in a courtesy beep) and a timeout timer that cuts off anyone talking too long.
 * <p>
 * To transmit and receive at once through one antenna it needs a duplexer on its back, top or bottom, with the
 * antenna's coax on the duplexer. With an antenna but no duplexer its own transmitter deafens its receiver: every
 * signal makes it key up, lose the signal, drop, and key up again, a string of short bursts of noise ("kerchunking").
 * With no antenna at all it works through the bare connector, over a few blocks.
 */
public class VHFRepeaterBlockEntity extends VHFRadioBlockEntity {

	/** Ticks without an input frame before the user counts as having let go. */
	public static final int INPUT_GAP_TICKS = 3;
	/** One kerchunk: noise this many ticks, then deaf for the rest of the cycle. */
	public static final int KERCHUNK_BURST_TICKS = 3;
	public static final int KERCHUNK_CYCLE_TICKS = 8;
	public static final int MAX_HANG_TICKS = 100;
	public static final int MAX_TIMEOUT_TICKS = 10 * 60 * 20;
	public static final int MAX_ID_INTERVAL_TICKS = 30 * 60 * 20;

	public static final float DEFAULT_OUTPUT = 146_940_000.0F;
	public static final float DEFAULT_INPUT = 146_340_000.0F;

	// Settings (saved, and synced to the screen).
	protected float txFrequency = DEFAULT_OUTPUT;
	protected float rxTone = Ctcss.NONE;
	protected float txTone = Ctcss.NONE;
	protected String callsign = "";
	protected int idIntervalTicks = 10 * 60 * 20;
	protected int hangTicks = 40;
	protected int timeoutTicks = 3 * 60 * 20;
	protected boolean txEnabled = true;
	protected boolean speakerEnabled = false;
	protected boolean micEnabled = false;

	// Running state. Input times are written from the voice thread.
	protected volatile long lastInputGameTime = -1L;
	protected volatile long inputStartGameTime = -1L;
	protected volatile long lastLocalGameTime = -1L; // The front panel mic.
	protected volatile boolean timedOut = false;
	protected volatile boolean hasDuplexer = false;
	@Nullable
	private volatile DuplexerNetworkObject duplexerCavities = null; // For desense; read on the voice thread.
	protected volatile boolean hasAntenna = false;
	private boolean keyed = false;
	private boolean beepPending = false;
	private long hangUntil = -1L;
	private long lastIdGameTime = -1L;
	private boolean awake = false; // Woken by use; sleeps again after an ID interval with no use (not saved: wakes on use).
	private long lastUseGameTime = -1L;
	private int kerchunkTicks = 0;
	private final ConcurrentLinkedQueue<short[]> generated = new ConcurrentLinkedQueue<>();
	private final UUID voiceId;
	// An autopatch linked to it (RepeaterAutopatchBlockEntity), as of the game time it last said so; read on the voice thread.
	@Nullable
	private volatile RepeaterAutopatchBlockEntity patch = null;
	private volatile long patchSeenGameTime = -1L;
	protected volatile long lastPatchGameTime = -1L; // Phone audio last went out.
	private final UUID patchVoiceId;
	/** Who placed it (saved, never synced): the Repeater Owner advancement goes to them. */
	@Nullable
	private UUID placer = null;
	/** The last talker it passed on whose advancement check was sent (voice thread): one check per new talker. */
	@Nullable
	private volatile UUID lastRelayedTalker = null;

	public VHFRepeaterBlockEntity(BlockPos pos, BlockState state) {
		this(RadiocraftBlockEntities.VHF_REPEATER.get(), pos, state);
	}

	protected VHFRepeaterBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<? extends com.arrl.radiocraft.common.blockentities.radio.RadioBlockEntity> type, BlockPos pos, BlockState state) {
		super(type, pos, state, Band.getBand("2m"));
		frequency = DEFAULT_INPUT;
		voiceId = UUID.nameUUIDFromBytes(("radiocraft-repeater-" + pos.asLong()).getBytes(StandardCharsets.UTF_8));
		patchVoiceId = UUID.nameUUIDFromBytes(("radiocraft-autopatch-" + pos.asLong()).getBytes(StandardCharsets.UTF_8));
	}

	// -------------------- SETTINGS --------------------

	public float getRxFrequency() {
		return frequency;
	}

	public float getTxFrequency() {
		return txFrequency;
	}

	public float getRxTone() {
		return rxTone;
	}

	public float getTxTone() {
		return txTone;
	}

	public String getCallsign() {
		return callsign;
	}

	public int getIdIntervalTicks() {
		return idIntervalTicks;
	}

	public int getHangTicks() {
		return hangTicks;
	}

	public int getTimeoutTicks() {
		return timeoutTicks;
	}

	public boolean isTxEnabled() {
		return txEnabled;
	}

	public boolean isSpeakerEnabled() {
		return speakerEnabled;
	}

	public boolean isMicEnabled() {
		return micEnabled;
	}

	/**
	 * Applies the settings present in {@code tag} (keys as in {@link #writeSettings}), each checked and clamped, and
	 * leaves the others alone. The screen sends only what it changed.
	 */
	public void applySettings(CompoundTag tag) {
		int step = getFrequencyStep();
		if(tag.contains("rxFrequency"))
			frequency = clampToBand(tag.getFloat("rxFrequency"), step);
		if(tag.contains("txFrequency"))
			txFrequency = clampToBand(tag.getFloat("txFrequency"), step);
		if(tag.contains("rxTone"))
			rxTone = Ctcss.sanitize(tag.getFloat("rxTone"));
		if(tag.contains("txTone"))
			txTone = Ctcss.sanitize(tag.getFloat("txTone"));
		if(tag.contains("callsign"))
			callsign = RepeaterAudio.sanitizeCallsign(tag.getString("callsign"));
		if(tag.contains("idInterval"))
			idIntervalTicks = Mth.clamp(tag.getInt("idInterval"), 0, MAX_ID_INTERVAL_TICKS);
		if(tag.contains("hang"))
			hangTicks = Mth.clamp(tag.getInt("hang"), 0, MAX_HANG_TICKS);
		if(tag.contains("timeout"))
			timeoutTicks = Mth.clamp(tag.getInt("timeout"), 0, MAX_TIMEOUT_TICKS);
		if(tag.contains("tx"))
			txEnabled = tag.getBoolean("tx");
		if(tag.contains("speaker"))
			speakerEnabled = tag.getBoolean("speaker");
		if(tag.contains("mic"))
			micEnabled = tag.getBoolean("mic");
		if(level != null && !level.isClientSide)
			updateIsReceiving();
		setChanged();
		updateBlock();
		registerRepeater();
	}

	private float clampToBand(float hz, int step) {
		Band band = getBand();
		if(band == null)
			return hz;
		float clamped = Math.max(band.minFrequency(), Math.min(band.maxFrequency(), hz));
		return snapToStep(band, clamped, step, 0);
	}

	protected void writeSettings(CompoundTag nbt) {
		nbt.putFloat("txFrequency", txFrequency);
		nbt.putFloat("rxTone", rxTone);
		nbt.putFloat("txTone", txTone);
		nbt.putString("callsign", callsign);
		nbt.putInt("idInterval", idIntervalTicks);
		nbt.putInt("hang", hangTicks);
		nbt.putInt("timeout", timeoutTicks);
		nbt.putBoolean("tx", txEnabled);
		nbt.putBoolean("speaker", speakerEnabled);
		nbt.putBoolean("mic", micEnabled);
	}

	@Override
	protected void setupSaveTag(CompoundTag nbt) {
		super.setupSaveTag(nbt);
		writeSettings(nbt);
		nbt.putBoolean("hasDuplexer", hasDuplexer);
	}

	/** Notes who placed it (the placing event, {@code common/advancements/AdvancementEvents}). */
	public void setPlacer(@Nullable UUID placer) {
		this.placer = placer;
		setChanged();
	}

	@Nullable
	public UUID getPlacer() {
		return placer;
	}

	/** The placer goes in the world save only: the client sync tag (setupSaveTag) never carries it. */
	@Override
	protected void saveAdditional(@NotNull CompoundTag nbt, net.minecraft.core.HolderLookup.@NotNull Provider registries) {
		super.saveAdditional(nbt, registries);
		if(placer != null)
			nbt.putUUID("placer", placer);
	}

	@Override
	public @NotNull CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.@NotNull Provider registries) {
		CompoundTag tag = super.getUpdateTag(registries);
		tag.remove("placer");
		return tag;
	}

	@Override
	protected void loadAdditional(@NotNull CompoundTag nbt, net.minecraft.core.HolderLookup.@NotNull Provider registries) {
		super.loadAdditional(nbt, registries);
		if(nbt.hasUUID("placer"))
			placer = nbt.getUUID("placer");
	}

	@Override
	protected void readSaveTag(CompoundTag nbt) {
		super.readSaveTag(nbt);
		if(nbt.contains("txFrequency")) {
			int step = getFrequencyStep();
			txFrequency = clampToBand(nbt.getFloat("txFrequency"), step);
			rxTone = Ctcss.sanitize(nbt.getFloat("rxTone"));
			txTone = Ctcss.sanitize(nbt.getFloat("txTone"));
			callsign = RepeaterAudio.sanitizeCallsign(nbt.getString("callsign"));
			idIntervalTicks = Mth.clamp(nbt.getInt("idInterval"), 0, MAX_ID_INTERVAL_TICKS);
			hangTicks = Mth.clamp(nbt.getInt("hang"), 0, MAX_HANG_TICKS);
			timeoutTicks = Mth.clamp(nbt.getInt("timeout"), 0, MAX_TIMEOUT_TICKS);
			txEnabled = nbt.getBoolean("tx");
			speakerEnabled = nbt.getBoolean("speaker");
			micEnabled = nbt.getBoolean("mic");
		}
		hasDuplexer = nbt.getBoolean("hasDuplexer");
	}

	/**
	 * Repeater Owner: someone's voice went out through it. Once per new talker (one field read per frame otherwise), the
	 * server thread checks the talker is a player other than the placer and grants the placer (now or at login).
	 */
	private void relayed(@Nullable UUID talker) {
		UUID owner = placer;
		if(owner == null || talker == null || talker.equals(owner) || talker.equals(lastRelayedTalker) || level == null || level.getServer() == null)
			return;
		lastRelayedTalker = talker;
		net.minecraft.server.MinecraftServer server = level.getServer();
		server.execute(() -> {
			if(com.arrl.radiocraft.common.advancements.RadiocraftAdvancements.player(server, talker) != null)
				com.arrl.radiocraft.common.advancements.RadiocraftAdvancements.grant(server, owner, com.arrl.radiocraft.common.advancements.RadiocraftAdvancements.REPEATER_OWNER);
		});
	}

	// -------------------- REPEATER DIRECTORY --------------------

	/** Ticks between refreshes of this repeater's entry in {@link RepeaterRegistry}. */
	private static final long REGISTRY_REFRESH_TICKS = 100L;
	private boolean chunkUnloading = false;

	/**
	 * Tells {@link RepeaterRegistry} what users hear of this repeater: the radio computer's Repeater Directory knows it
	 * by the voice id of its beep and ID (computer apps 2, 2026-11-06). Server only.
	 */
	private void registerRepeater() {
		if(level == null || level.isClientSide)
			return;
		RepeaterRegistry.update(voiceId, level.dimension(), com.arrl.radiocraft.compat.sable.Sublevels.world(level, worldPosition), callsign,
				txFrequency, frequency, rxTone, txTone, this instanceof CommercialRepeaterBlockEntity);
	}

	@Override
	public void onLoad() {
		super.onLoad();
		chunkUnloading = false;
		registerRepeater();
	}

	@Override
	public void onChunkUnloaded() {
		chunkUnloading = true; // Unloaded, not broken: radios may have heard it just before, so the registry keeps it.
		super.onChunkUnloaded();
	}

	@Override
	public void setRemoved() {
		if(level != null && !level.isClientSide && !chunkUnloading)
			RepeaterRegistry.remove(voiceId);
		super.setRemoved();
	}

	// -------------------- RADIO HOOKS --------------------

	/** A repeater's input and output stay inside its band. */
	@Override
	public boolean tunesOutOfBand() {
		return false;
	}

	/** Not a ham rig's transmitter: nothing to inhibit (its output is clamped to the band anyway). */
	@Override
	public boolean limitsTransmitToBand() {
		return false;
	}

	@Override
	public float getTransmitFrequency() {
		return txFrequency;
	}

	/** The antenna and duplexer are matched for what goes out: the output. */
	@Override
	public float getSwrFrequency() {
		return txFrequency;
	}

	@Override
	public float getTransmitTone() {
		return txTone;
	}

	@Override
	public float getToneSquelch() {
		return rxTone;
	}

	/** The radio's offset and tone (from {@link VHFRadioBlockEntity}) are replaced by the two frequencies and tones. */
	@Override
	public void setOffsetHz(int offset) {}

	@Override
	public void setCtcssTone(float tone) {}

	/** The repeater listens whenever it is on; the speaker switch only decides whether it plays what it hears. */
	/** A repeater listens on its input while it sends on its output. */
	@Override
	protected boolean hearsWhileTransmitting() {
		return true;
	}

	@Override
	protected boolean isListening() {
		return isPowered();
	}

	@Override
	public void updateIsReceiving() {
		if(level != null && !level.isClientSide() && getNetworkObject(level, worldPosition) instanceof RadioNetworkObject networkObject) {
			networkObject.setTransmitting(keyed || kerchunkTicks > 0);
			getVoiceReceiver().setReceiving(networkObject.isPowered && speakerEnabled);
		}
	}

	/** The front panel mic picks up players near the repeater while MIC is on (and the transmitter is enabled). */
	@Override
	public boolean canTransmitVoice() {
		return micEnabled && txEnabled && isPowered();
	}

	@Override
	public void acceptVoicePacket(de.maxhenkel.voicechat.api.ServerLevel level, short[] rawAudio, UUID sourcePlayer) {
		lastLocalGameTime = this.level == null ? 0L : this.level.getGameTime();
		super.acceptVoicePacket(level, rawAudio, sourcePlayer);
		recordTransmit();
	}

	/** No PTT to mute the receiver: the repeater hears while it transmits (that is what the duplexer is for). */
	@Override
	public boolean isReceiverMuted() {
		return false;
	}

	@Override
	public boolean shouldPlayStatic() {
		return false; // FM, squelched.
	}

	/** The repeater's microphone is built in (its MIC switch), not on a cord. */
	@Override
	public boolean canLendHandMic() {
		return false;
	}

	/** A repeater folds its power back on a bad SWR instead of burning out. */
	@Override
	protected boolean canBlow() {
		return false;
	}

	// -------------------- REPEATING --------------------

	/** Its duplexer's cavities keep transmitters off its input; what leaks through its own is worked out in {@link #receiveVoice}. */
	@Override
	protected double desense(com.arrl.radiocraft.api.antenna.IAntennaPacket packet) {
		return 1.0D;
	}

	/**
	 * A repeater passes on what it hears as it is: relaying (from inside {@link #receiveVoice}) a digital signal goes
	 * out digital with its key, so an encrypted call stays encrypted through it. Its own beeps and IDs are analog.
	 */
	@Override
	protected com.arrl.radiocraft.common.radio.voice.DigitalVoice.Mode transmitMode() {
		return com.arrl.radiocraft.common.radio.voice.DigitalVoice.current();
	}

	/** A signal on the input with the right tone is repeated on the output as it arrives. Voice chat thread. */
	@Override
	public boolean receiveVoice(AntennaVoicePacket packet) {
		DuplexerNetworkObject cavities = duplexerCavities;
		if(cavities != null && isTransmitting()) // Its own transmitter leaks into the receiver through a badly tuned duplexer.
			packet.setStrength(packet.getStrength() * cavities.desense(frequency, txFrequency));
		short[] clean = packet.getRawAudio().clone(); // The speaker's processing works on the packet's audio in place.
		boolean heard = super.receiveVoice(packet);
		if(heard)
			onInput(clean, packet);
		return heard;
	}

		// -------------------- REPEATER TO REPEATER (2026-11-09) --------------------

	/**
	 * The repeaters a frame has been through on its way here, while a repeater is transmitting it on this thread. A
	 * repeater hearing another's output does not repeat it at once (inside that transmission, which for two repeaters
	 * on each other's frequencies recursed until the stack overflowed): it queues it and sends it on its next tick, one
	 * relay a tick. A frame that comes back to a repeater it has been through is a loop: it howls louder each time
	 * round ({@link #feedback}) until the timeout timers drop the transmitters, or never starts with
	 * {@code repeater_loop_protection}.
	 */
	private static final ThreadLocal<Relay> RELAY = new ThreadLocal<>();

	/** A frame's way so far: the repeaters it has been through, and how many times it has come back round. */
	private record Relay(java.util.Set<Long> path, int loops, boolean tail) {
		Relay(java.util.Set<Long> path, int loops) {
			this(path, loops, false);
		}
	}

	/** A frame heard from another repeater, to send on the next tick. */
	private record Queued(short[] audio, java.util.UUID source, java.util.Set<Long> path, int loops, boolean tail) {}

	private final java.util.concurrent.ConcurrentLinkedQueue<Queued> relayQueue = new java.util.concurrent.ConcurrentLinkedQueue<>();
	/** Most frames waiting at once; older ones go (a looping pair cannot pile them up). */
	private static final int RELAY_QUEUE_MAX = 6;
	/** A loop round more times than this stops, timeout or not (about half a minute between two repeaters). */
	static final int MAX_LOOPS = 300;
	/** The feedback howl's phase, kept between frames so it does not click. */
	private double howlPhase = 0.0D;

	/** Sends {@code audio} with the repeaters it has been through known to any repeater that hears it. */
	private void transmitRelayed(ServerLevel serverLevel, short[] audio, java.util.UUID source, Relay relay) {
		Relay was = RELAY.get();
		RELAY.set(relay);
		try {
			transmitVoice(() -> serverLevel, audio, txFrequency, source, txTone);
		}
		finally {
			if(was == null)
				RELAY.remove();
			else
				RELAY.set(was);
		}
	}

	/** Sends up to a tick's worth of frames heard from other repeaters. Server thread. */
	private void tickRelayQueue(ServerLevel serverLevel) {
		int frames = serverLevel.getGameTime() % 2 == 0 ? 3 : 2;
		for(int i = 0; i < frames; i++) {
			Queued next = relayQueue.poll();
			if(next == null)
				return;
			short[] audio = next.loops() > 0 ? feedback(next.audio(), next.loops()) : next.audio();
			transmitRelayed(serverLevel, audio, next.source(), new Relay(next.path(), next.loops(), next.tail()));
			recordTransmit();
			relayed(next.source());
		}
	}

	/**
	 * A frame gone round a loop {@code loops} times: the voice smears and fades under a howl that grows each time
	 * round, as two repeaters feeding each other sound. A new array.
	 */
	short[] feedback(short[] pcm, int loops) {
		short[] out = new short[pcm.length];
		double howl = Math.min(0.85D, 0.12D + loops * 0.04D), voice = Math.max(0.1D, 1.0D - loops * 0.08D);
		double hz = 1150.0D + 180.0D * Math.sin(loops * 0.7D); // Wanders a little as it builds.
		double step = 2.0D * Math.PI * hz / 48_000.0D;
		java.util.Random noise = new java.util.Random(loops * 31L + pcm.length);
		for(int i = 0; i < pcm.length; i++) {
			howlPhase += step;
			if(howlPhase > 2.0D * Math.PI)
				howlPhase -= 2.0D * Math.PI;
			double sample = pcm[i] * voice + Math.sin(howlPhase) * howl * 26000.0D + (noise.nextDouble() - 0.5D) * howl * 6000.0D;
			out[i] = (short)Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(sample)));
		}
		return out;
	}

	private void onInput(short[] audio, AntennaVoicePacket packet) {
		Relay from = RELAY.get();
		if(from != null && com.arrl.radiocraft.RadiocraftServerConfig.REPEATER_LOOP_PROTECTION.get()
				&& (from.tail() || from.path().contains(worldPosition.asLong())))
			return; // Loop protection: another repeater's own tail, or something that has been through here, is not input.
		long now = level == null ? 0L : level.getGameTime();
		if(lastInputGameTime < 0 || now - lastInputGameTime > INPUT_GAP_TICKS) { // A new over.
			inputStartGameTime = now;
			timedOut = false;
		}
		lastInputGameTime = now;
		RepeaterAutopatchBlockEntity autopatch = patch;
		if(autopatch != null && now - patchSeenGameTime <= 2)
			autopatch.fromRadio(packet.getLevel(), audio); // Down the phone line, whatever the transmitter is doing.
		if(!txEnabled)
			return;
		if(timeoutTicks > 0 && now - inputStartGameTime > timeoutTicks) {
			if(!timedOut && level instanceof ServerLevel server && packet.getSourcePlayer() != null) { // All mouth, no ears (2026-11-20).
				java.util.UUID talker = packet.getSourcePlayer();
				server.getServer().execute(() -> com.arrl.radiocraft.common.advancements.RadiocraftAdvancements.grant(server.getServer(), talker,
						com.arrl.radiocraft.common.advancements.RadiocraftAdvancements.ALLIGATOR));
			}
			timedOut = true; // Talked too long: the transmitter drops until they let go.
			return;
		}
		if(isKerchunking())
			return; // The tick keys it up and down; the voice never gets through.
				ServerLevel serverLevel = packet.getLevel();
		long self = worldPosition.asLong();
		Relay heardFrom = RELAY.get();
		if(heardFrom != null) { // Another repeater's output: next tick, not inside its transmission.
			boolean loop = heardFrom.path().contains(self);
			if(loop && com.arrl.radiocraft.RadiocraftServerConfig.REPEATER_LOOP_PROTECTION.get())
				return; // Been through here already: protection stops the loop.
			int loops = heardFrom.loops() + (loop ? 1 : 0);
			if(loops > MAX_LOOPS)
				return;
			java.util.Set<Long> path = new java.util.HashSet<>(heardFrom.path());
			path.add(self);
			relayQueue.add(new Queued(audio, packet.getSourcePlayer(), path, loops, heardFrom.tail()));
			while(relayQueue.size() > RELAY_QUEUE_MAX)
				relayQueue.poll();
			return;
		}
		// The moderation log notes it as repeated, linked to the transmission it heard (logged once, at its source).
		boolean logged = ModerationHooks.recording();
		ModerationHooks.Tag was = logged ? ModerationHooks.push(ModerationHooks.Tag.repeated(packet)) : null;
		try {
			transmitRelayed(serverLevel, audio, packet.getSourcePlayer(), new Relay(java.util.Set.of(self), 0));
		}
		finally {
			if(logged)
				ModerationHooks.pop(was);
		}
		recordTransmit();
		relayed(packet.getSourcePlayer());
	}

	/** True when the repeater has an antenna but no duplexer: its own transmitter deafens it. */
	public boolean isKerchunking() {
		return hasAntenna && !hasDuplexer;
	}

	/** True for a repeater with its duplexer built in (the commercial repeater): no duplexer block needed. */
	protected boolean hasBuiltInDuplexer() {
		return false;
	}

	public boolean hasDuplexer() {
		return hasDuplexer;
	}

	/** True while a signal is coming in on the input (with the right tone). */
	public boolean isInputActive() {
		return level != null && lastInputGameTime >= 0 && level.getGameTime() - lastInputGameTime <= INPUT_GAP_TICKS;
	}

	/** True while the repeater has its transmitter up (repeating, hanging, beeping, sending its ID, or kerchunking). */
	public boolean isTransmitting() {
		return level != null && lastTransmitGameTime >= 0 && level.getGameTime() - lastTransmitGameTime <= 2;
	}

	public boolean isTimedOut() {
		return timedOut && isInputActive();
	}

	// -------------------- AUTOPATCH --------------------

	/** An autopatch linked to it says so, every tick: what comes in on the input goes down its phone line. */
	public void attachPatch(RepeaterAutopatchBlockEntity autopatch) {
		patch = autopatch;
		patchSeenGameTime = level == null ? 0L : level.getGameTime();
	}

	/** True if it can put anything out for an autopatch: on, transmitter enabled, and not deafening itself. */
	public boolean canPatch() {
		return isPowered() && txEnabled && !isKerchunking();
	}

	/**
	 * One frame of phone audio from an autopatch, out on the output as it arrives. Half duplex: while a signal is
	 * coming in on the input, the frame is dropped. Voice chat thread. Returns true if it went out.
	 */
	public boolean transmitPatched(de.maxhenkel.voicechat.api.ServerLevel voiceLevel, short[] frame) {
		if(level == null || !canPatch() || isInputActive())
			return false;
		lastPatchGameTime = level.getGameTime();
		ModerationHooks.Tag was = ModerationHooks.push(ModerationHooks.Tag.AUTOPATCH); // The phone caller, for the moderation log.
		try {
			transmitVoice(voiceLevel, frame, txFrequency, patchVoiceId, txTone);
		}
		finally {
			ModerationHooks.pop(was);
		}
		recordTransmit();
		return true;
	}

	/** Tones from an autopatch (a beep, the ring), queued on the output after anything already waiting. Server thread. */
	public void queueTones(java.util.List<short[]> frames) {
		if(level == null || !canPatch() || frames.isEmpty())
			return;
		generated.addAll(frames);
		awake = true;
		lastUseGameTime = level.getGameTime();
		if(!keyed) {
			keyed = true;
			hangUntil = level.getGameTime();
			updateIsReceiving();
		}
	}

	/** Drops the tones not yet sent (the ring stops when the call is answered). */
	public void clearTones() {
		generated.clear();
	}

	/** True while tones are waiting to go out. */
	public boolean hasTones() {
		return !generated.isEmpty();
	}

	/** The game time phone audio from an autopatch last went out, -1 for never. */
	public long getLastPatchGameTime() {
		return lastPatchGameTime;
	}

	@Override
	protected void additionalTick() {
		super.additionalTick();
		if(!(level instanceof ServerLevel serverLevel))
			return;
		long now = serverLevel.getGameTime();
		if(Math.floorMod(now + worldPosition.asLong(), REGISTRY_REFRESH_TICKS) == 0L)
			registerRepeater(); // Cheap: nothing new is made unless something changed (a ship carried it, say).
		RadioNetworkObject networkObject = IBENetworks.getObject(level, worldPosition) instanceof RadioNetworkObject no ? no : null;
		boolean powered = networkObject != null && networkObject.isPowered;
		Direction duplexerSide = RepeaterNetworkObject.findDuplexerSide(level, worldPosition);
		boolean duplexer = duplexerSide != null || hasBuiltInDuplexer();
		DuplexerNetworkObject cavities = duplexerSide != null && IBENetworks.getObject(level, worldPosition.relative(duplexerSide)) instanceof DuplexerNetworkObject found ? found : null;
		if(cavities != null)
			cavities.followRepeater(frequency, txFrequency); // Factory tuned until a player turns a screw.
		duplexerCavities = cavities;
		hasAntenna = networkObject != null && !networkObject.getAntennas().isEmpty();
		if(duplexer != hasDuplexer) {
			hasDuplexer = duplexer;
			setChanged();
			updateBlock();
		}

		boolean wasKeyed = keyed || kerchunkTicks > 0;
		if(!powered || !txEnabled) {
			keyed = false;
			kerchunkTicks = 0;
			generated.clear();
		}
		else if(isKerchunking())
			tickKerchunk(serverLevel, now);
				else {
			tickRelayQueue(serverLevel); // Frames heard from other repeaters, one relay a tick.
			tickRepeat(serverLevel, now);
		}
		if(!powered || !txEnabled || isKerchunking())
			relayQueue.clear();
		if(wasKeyed != (keyed || kerchunkTicks > 0))
			updateIsReceiving(); // Transmit draw while keyed.
	}

	/** An over this short or shorter is a kerchunk: keyed up to hear the repeater, nothing said. */
	public static final int KERCHUNK_TICKS = 10;
	/** Kerchunks in a row that earn the "?". */
	public static final int KERCHUNKS = 3;
	/** Kerchunks further apart than this do not count as in a row. */
	public static final int KERCHUNK_GAP_TICKS = 60 * 20;
	private int kerchunks;
	private long lastKerchunk = Long.MIN_VALUE;

	/** Counts an over of {@code length} ticks ending at {@code now}; true when it is the {@link #KERCHUNKS}th kerchunk running. */
	public boolean kerchunked(long length, long now) {
		if(length < 0 || length > KERCHUNK_TICKS) {
			kerchunks = 0;
			return false;
		}
		if(lastKerchunk == Long.MIN_VALUE || now - lastKerchunk > KERCHUNK_GAP_TICKS)
			kerchunks = 0;
		lastKerchunk = now;
		if(++kerchunks < KERCHUNKS)
			return false;
		kerchunks = 0;
		return true;
	}

	private void tickRepeat(ServerLevel serverLevel, long now) {
		kerchunkTicks = 0;
		boolean input = isInputActive() && !timedOut;
		boolean local = lastLocalGameTime >= 0 && now - lastLocalGameTime <= INPUT_GAP_TICKS;
		if(input || local) { // The voice is going out as it arrives; just keep the hang timer topped up.
			awake = true;
			lastUseGameTime = now;
			keyed = true;
			beepPending = true;
			hangUntil = now + hangTicks;
			return;
		}
		if(lastPatchGameTime >= 0 && now - lastPatchGameTime <= INPUT_GAP_TICKS) { // The phone talking through an autopatch.
			awake = true;
			lastUseGameTime = now;
			keyed = true;
			hangUntil = now + hangTicks;
			return;
		}
		if(!keyed) {
			idleId(now);
			if(!keyed)
				return;
		}
		if(beepPending) {
			beepPending = false;
			// Kerchunkers (2026-11-20): the third bare key-up in a row gets a Morse "?" instead of the courtesy beep.
			if(kerchunked(lastInputGameTime - inputStartGameTime, now))
				generated.addAll(RepeaterAudio.morse("?"));
			else
				generated.addAll(RepeaterAudio.courtesyBeep());
			if(isIdDue(now)) {
				generated.addAll(RepeaterAudio.morse(callsign));
				lastIdGameTime = now;
			}
		}
		int frames = now % 2 == 0 ? 3 : 2; // 2.5 frames of 20 ms per 50 ms tick.
		ModerationHooks.Tag was = ModerationHooks.push(ModerationHooks.Tag.SKIP); // Beeps, hang time and its ID: not logged.
		try {
			for(int i = 0; i < frames; i++) {
				short[] frame = generated.poll();
				if(frame == null) {
					if(now > hangUntil)
						break;
					frame = RepeaterAudio.silence(); // Carrier up, nobody talking.
				}
				transmitRelayed(serverLevel, frame, voiceId, new Relay(java.util.Set.of(worldPosition.asLong()), 0, true)); // Its own tail.
				recordTransmit();
			}
		}
		finally {
			ModerationHooks.pop(was);
		}
		if(generated.isEmpty() && now > hangUntil)
			keyed = false;
	}

	/**
	 * Awake and idle with an ID due: key up and send it. If nobody has used the repeater since an interval before
	 * this ID, it is the last one: the repeater goes back to sleep and stays silent until someone uses it again.
	 */
	private void idleId(long now) {
		if(!awake || !isIdDue(now))
			return;
		generated.addAll(RepeaterAudio.morse(callsign));
		lastIdGameTime = now;
		keyed = true;
		hangUntil = now;
		if(lastUseGameTime < 0 || now - lastUseGameTime >= idIntervalTicks)
			awake = false;
	}

	/** True between being used and its last ID after an interval of silence. */
	public boolean isAwake() {
		return awake;
	}

	private boolean isIdDue(long now) {
		return !callsign.isEmpty() && idIntervalTicks > 0 && (lastIdGameTime < 0 || now - lastIdGameTime >= idIntervalTicks);
	}

	/**
	 * No duplexer: a signal keys the transmitter up, which deafens the receiver, so it drops, hears the signal again
	 * and keys up again. Out comes a burst of noise every few ticks for as long as someone is talking.
	 */
	private void tickKerchunk(ServerLevel serverLevel, long now) {
		keyed = false;
		generated.clear();
		if(kerchunkTicks == 0 && !isInputActive())
			return;
		int phase = kerchunkTicks % KERCHUNK_CYCLE_TICKS;
		kerchunkTicks++;
		if(phase < KERCHUNK_BURST_TICKS) {
			int frames = now % 2 == 0 ? 3 : 2;
			ModerationHooks.Tag was = ModerationHooks.push(ModerationHooks.Tag.SKIP); // Noise bursts: not logged.
			try {
				for(int i = 0; i < frames; i++) {
					transmitVoice(() -> serverLevel, RepeaterAudio.noise(0.35D, now * 7L + i), txFrequency, voiceId, txTone);
					recordTransmit();
				}
			}
			finally {
				ModerationHooks.pop(was);
			}
		}
		if(phase == KERCHUNK_CYCLE_TICKS - 1 && !isInputActive())
			kerchunkTicks = 0; // Nobody talking any more: it stays down.
	}

	/** Number of bursts sent so far in the current kerchunk run, for tests. */
	public int getKerchunkTicks() {
		return kerchunkTicks;
	}

	// -------------------- MENU --------------------

	public static final int DATA_DUPLEXER = 2;
	public static final int DATA_INPUT = 3;
	public static final int DATA_TRANSMIT = 4;
	public static final int DATA_ANTENNA = 5;
	public static final int REPEATER_DATA_COUNT = 6;

	@Override
	public ContainerData getDataSlots() {
		if(level == null || level.isClientSide)
			return new SimpleContainerData(REPEATER_DATA_COUNT);
		ContainerData radio = super.getDataSlots();
		return new ContainerData() {
			@Override
			public int get(int index) {
				return switch(index) {
					case DATA_DUPLEXER -> hasDuplexer ? 1 : 0;
					case DATA_INPUT -> isInputActive() ? (timedOut ? 2 : 1) : 0;
					case DATA_TRANSMIT -> isTransmitting() ? 1 : 0;
					case DATA_ANTENNA -> hasAntenna ? 1 : 0;
					default -> radio.get(index);
				};
			}

			@Override
			public void set(int index, int value) {}

			@Override
			public int getCount() {
				return REPEATER_DATA_COUNT;
			}
		};
	}

	@Override
	public @NotNull Component getDisplayName() {
		return Component.translatable("container.radiocraft.vhf_repeater");
	}

	@Nullable
	@Override
	public AbstractContainerMenu createMenu(int id, @NotNull Inventory playerInventory, @NotNull Player player) {
		return new VHFRepeaterMenu(id, this);
	}

	@Override
	public BENetworkObject createNetworkObject() {
		return new RepeaterNetworkObject(level, worldPosition, CommonConfig.VHF_REPEATER_TRANSMIT_TICK.get(), CommonConfig.VHF_REPEATER_RECEIVE_TICK.get());
	}

	/** No STEP setting: a repeater keeps the channel step (2026-11-14). */
	@Override
	public boolean hasTuneStep() {
		return false;
	}
}
