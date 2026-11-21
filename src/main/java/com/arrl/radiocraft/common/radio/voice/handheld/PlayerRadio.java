package com.arrl.radiocraft.common.radio.voice.handheld;

import com.arrl.radiocraft.common.items.VHFHandheldItem;
import com.arrl.radiocraft.common.radio.crystal.CrystalQuality;
import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.api.antenna.IAntenna;
import com.arrl.radiocraft.api.antenna.IAntennaType;
import com.arrl.radiocraft.api.blockentities.radio.IVoiceTransmitter;
import com.arrl.radiocraft.api.capabilities.IVHFHandheldCapability;
import com.arrl.radiocraft.common.capabilities.RadiocraftCapabilities;
import com.arrl.radiocraft.common.init.RadiocraftItems;
import com.arrl.radiocraft.common.radio.Band;
import com.arrl.radiocraft.common.radio.BandUtils;
import com.arrl.radiocraft.common.radio.IVoiceReceiver;
import com.arrl.radiocraft.common.radio.antenna.AntennaCWPacket;
import com.arrl.radiocraft.common.radio.antenna.AntennaDataPacket;
import com.arrl.radiocraft.common.radio.data.HandheldAprsStation;
import com.arrl.radiocraft.common.radio.data.TncPacket;
import com.arrl.radiocraft.common.datacomponents.HandheldAprs;
import com.arrl.radiocraft.common.init.RadiocraftDataComponent;
import com.arrl.radiocraft.common.radio.antenna.data.AntennaData;
import com.arrl.radiocraft.common.radio.antenna.AntennaNetwork;
import com.arrl.radiocraft.common.radio.antenna.AntennaVoicePacket;
import com.arrl.radiocraft.common.radio.antenna.networks.AntennaNetworkManager;
import com.arrl.radiocraft.common.radio.antenna.types.RubberDuckyAntennaType;
import com.arrl.radiocraft.common.radio.antenna.data.RubberDuckyAntennaData;
import com.arrl.radiocraft.common.radio.morse.CWBuffer;
import com.arrl.radiocraft.common.radio.solar.Aurora;
import com.arrl.radiocraft.common.radio.solar.SporadicE;
import com.arrl.radiocraft.common.radio.terrain.TerrainPropagation;
import com.arrl.radiocraft.compat.curios.CuriosCompat;
import com.arrl.radiocraft.common.radio.voice.Ctcss;
import com.arrl.radiocraft.common.radio.voice.Detuning;
import com.arrl.radiocraft.common.radio.voice.RadioVoiceProcessor;
import com.arrl.radiocraft.common.radio.voice.ReceiverMix;
import com.arrl.radiocraft.common.radio.voice.RadiocraftVoicePlugin;
import de.maxhenkel.voicechat.api.ServerLevel;
import de.maxhenkel.voicechat.api.audiochannel.EntityAudioChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.lang.ref.WeakReference;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

/**
 * {@link PlayerRadio} acts as a container used for the transmission and receiving of signals for VHF handsets.
 */
public class PlayerRadio implements IVoiceTransmitter, IVoiceReceiver, IAntenna {

    private EntityAudioChannel receiveChannel = null;
    // Stations heard at once are lined up and mixed (FM capture); under this object's lock (receive is synchronized).
    private final com.arrl.radiocraft.common.radio.voice.VoiceMix.Aligner aligner = new com.arrl.radiocraft.common.radio.voice.VoiceMix.Aligner();
    private final com.arrl.radiocraft.common.radio.voice.VoiceMix.Renderer renderer = new com.arrl.radiocraft.common.radio.voice.VoiceMix.Renderer();
    private de.maxhenkel.voicechat.api.opus.OpusEncoder encoder; // The handheld's own, not the talker's (shared by every radio).
    private WeakReference<Player> playerRef = null; // Use a weak ref here, so it isn't able to permanently load the entity.
    private volatile AntennaNetwork network = null;

    private volatile List<SynchronousRadioState> radios = Collections.emptyList();
    //fun fact, all updates to volatile references are atomic inherently! AtomicReference is used here for readability
    //and to ensure programmers understand they don't need to synchronize on PlayerRadio to access this
    private final AtomicReference<IAntenna.AntennaPos> antennaPos = new AtomicReference<>();
    //position and level for voiceChannel;
    private volatile Vec3 voicePosition;
    private volatile Level voiceLevel;

    private boolean isUseHeld;
    private volatile boolean wornPttHeld; // The "talk on worn radio" key, for a handheld worn in a Curios slot.

    /** True while the player holds the "talk on worn radio" key (a handheld on the belt, a CB portable on the back). */
    public boolean isWornPttHeld() {
        return wornPttHeld;
    }
    private volatile boolean indoors; // No sky above the player's head, updated each tick on the server thread.
    /**
     * Where the player aims the handheld Yagi in their offhand (2026-11-15): {compass bearing, degrees up}, or null
     * without one. Updated each tick on the server thread, read by the satellites on any thread.
     */
    private volatile double[] yagiAim;

    public void setUseHeld(boolean useHeld) {
        this.isUseHeld = useHeld;
    }

    public void setWornPttHeld(boolean held) {
        this.wornPttHeld = held;
    }

    /** True while the player holds the use key (right click), as their client last reported. */
    public boolean isUseHeld() {
        return isUseHeld;
    }

    @SuppressWarnings("this-escape")
    public PlayerRadio(Player player) {
        tnc = new HandheldTnc(new TncHost(), player == null ? "nobody" : player.getUUID().toString());
        setPlayer(player);
    }

    /** Where the player aims the handheld Yagi in their offhand, {compass bearing, degrees up}; null without one. */
    @org.jetbrains.annotations.Nullable
    public double[] yagiAim() {
        return yagiAim;
    }

    /** Sets the aim as if the player held the handheld Yagi (for tests); null takes it away. */
    public void setYagiAimForTesting(@org.jetbrains.annotations.Nullable double[] aim) {
        this.yagiAim = aim;
    }

    @Override
    public boolean isIndoors() {
        return indoors;
    }

    public Player getPlayer() {
        return playerRef == null ? null : playerRef.get();
    }

    /**
     * Set the player reference for this object and update it's {@link AntennaNetwork}. If player is null, this radio
     * will be disconnected from all networks.
     * @param player The player to target.
     */
    public void setPlayer(Player player) {
        synchronized (this) {
            playerRef = new WeakReference<>(player);
            this.tick();
        }

        if(player != null)
            setNetwork(AntennaNetworkManager.getNetwork(AntennaNetworkManager.VHF_ID)); // Always swap to a new network in case it was a dimension change.
        else if(network != null) {
            network.removeAntenna(this);
            network = null;
        }
    }

    protected enum HandheldLocation{
        HELD,
        HOT_BAR,
        BACKPACK
    }

    /**
     * Ephemeral state for each handheld for each tick.
     * Each tick each radio gets a new SynchronousRadioState instance
     * that only lives until the next tick
     */
    protected static class SynchronousRadioState{

        final ItemStack item;

        final HandheldLocation itemLocation;

        final boolean canReceive;
        final boolean canTransmit;
        final boolean on; // Switched on, whatever its channel (a commercial radio's beacon receiver listens even on a blank one, 2026-11-11).

        final float frequency; // Where the radio really is: its dial frequency plus any crystal drift.
        final CrystalQuality crystal;

        final float gain;
        final float micGain;

        final float ctcssTone; // Sent under the voice (TX tone); 0 for none.
        final float rxTone; // Needed to open the squelch (RX tone); 0 for none.
        final int offsetHz; // Repeater offset: transmits this far from frequency.
        final com.arrl.radiocraft.common.datacomponents.HandheldAprs aprs; // The APRS module, null without one.

        // Commercial handhelds (CommercialHandheldItem): everything comes from the channel the knob is on.
        final boolean commercial;
        @org.jetbrains.annotations.Nullable
        final com.arrl.radiocraft.common.radio.commercial.CommercialChannel channel; // Null on an unprogrammed position (and for ham radios).
        final float txHz; // Where it transmits: the repeater offset on a ham radio, the channel's transmit frequency on a commercial one.
        final Band txBand; // The band its transmissions go out on (2m for ham handhelds, so out-of-band ones splatter).
        final int channelStep; // Adjacent-channel splatter step: the ham VHF step, or 12.5 kHz narrowband.
        final com.arrl.radiocraft.common.radio.voice.DigitalVoice.Mode txMode;
        @org.jetbrains.annotations.Nullable
        final com.arrl.radiocraft.common.radio.voice.DigitalVoice.Decoder decoder; // Null for an analog receiver.
        // Marine handhelds (MarineHandheldItem): the channel table's frequencies, 5 W or 1 W, dual watch on 16.
        final boolean marine;
        final float watchHz; // Dual watch: channel 16 as well (with priority), 0 for none.
        final float txPower; // Against a standard handheld's 1: the marine handheld's 1 W setting is less.

        //used for calculating average amplitude for power meter
        volatile long runningSampleSum=0; //stores the sum of the square of every sample since last tick
        volatile long runningSampleCount=0; //number of samples since last tick
        /** The strongest carrier heard since the last tick, 0 to 1: the RX lamp and meter read it, not the audio (FM, 2026-11-15). */
        volatile float carrier = 0.0F;

        public SynchronousRadioState(ItemStack item, boolean canReceive, boolean canTransmit, float frequency, HandheldLocation itemLocation, float gain, float micGain){
            this(item, canReceive, canTransmit, frequency, itemLocation, gain, micGain, 0.0f, 0, 0.0f);
        }

        public SynchronousRadioState(ItemStack item, boolean canReceive, boolean canTransmit, float frequency, HandheldLocation itemLocation, float gain, float micGain, float ctcssTone, int offsetHz, float rxTone){
            this.item = item;
            this.aprs = item.get(com.arrl.radiocraft.common.init.RadiocraftDataComponent.HANDHELD_APRS.value());
            this.commercial = com.arrl.radiocraft.common.items.CommercialHandheldItem.is(item);
            this.marine = com.arrl.radiocraft.common.items.MarineHandheldItem.is(item);
            if(commercial) { // Channelized: the knob's channel sets the frequencies and the tone, whatever the state says.
                com.arrl.radiocraft.common.radio.commercial.CommercialChannel on = com.arrl.radiocraft.common.items.CommercialHandheldItem.activeChannel(item);
                this.channel = on;
                this.frequency = on == null ? frequency : on.rxHz();
                this.ctcssTone = on == null ? 0.0f : on.analogTone();
                this.rxTone = this.ctcssTone;
                this.offsetHz = 0;
                this.txHz = on == null ? 0.0f : on.txHz();
                Band band = com.arrl.radiocraft.common.items.CommercialHandheldItem.transmitBand(item);
                this.txBand = band == null ? Band.getBand(Band.VHF_COMMERCIAL) : band;
                this.channelStep = com.arrl.radiocraft.common.radio.commercial.CommercialChannel.CHANNEL_STEP_HZ;
                this.txMode = on == null ? com.arrl.radiocraft.common.radio.voice.DigitalVoice.Mode.ANALOG : com.arrl.radiocraft.common.items.CommercialHandheldItem.transmitMode(item); // With the unit ID.
                this.decoder = on == null ? null : on.decoder();
                this.watchHz = 0.0f;
                this.txPower = 1.0f;
            }
            else if(marine) { // Channel-only: the marine channel sets the frequencies, whatever the state says.
                com.arrl.radiocraft.common.radio.MarineChannels.Region region = com.arrl.radiocraft.common.radio.marine.MarineRadios.region();
                com.arrl.radiocraft.common.radio.marine.MarineRadioState settings = com.arrl.radiocraft.common.items.MarineHandheldItem.state(item);
                this.channel = null;
                this.frequency = (float)settings.receiveHz(region);
                this.ctcssTone = 0.0f;
                this.rxTone = 0.0f;
                this.offsetHz = 0;
                this.txHz = (float)settings.transmitHz(region);
                this.txBand = com.arrl.radiocraft.common.radio.marine.MarineRadios.band(); // Commercial VHF: in band, no MARS splatter.
                this.channelStep = com.arrl.radiocraft.common.radio.marine.MarineRadioState.CHANNEL_STEP_HZ;
                this.txMode = com.arrl.radiocraft.common.radio.voice.DigitalVoice.Mode.ANALOG;
                this.decoder = null;
                this.watchHz = (float)settings.watchHz(region);
                this.txPower = settings.handheldPower(region);
            }
            else {
                this.channel = null;
                this.frequency = frequency;
                this.ctcssTone = ctcssTone;
                this.rxTone = rxTone;
                this.offsetHz = offsetHz;
                this.txHz = transmitFrequency(frequency, offsetHz);
                Band apiBand = item.getItem() instanceof com.arrl.radiocraft.api.items.IHandheldRadio api ? api.transmitBand(item) : null; // Another mod's handheld.
                this.txBand = apiBand != null ? apiBand : Band.getBand("2m");
                this.channelStep = RadiocraftServerConfig.VHF_FREQUENCY_STEP.get();
                this.txMode = com.arrl.radiocraft.common.radio.voice.DigitalVoice.Mode.ANALOG;
                this.decoder = null;
                this.watchHz = 0.0f;
                this.txPower = 1.0f;
            }
            boolean allowed = handheldMayTransmit(item, this.txHz);
            this.canTransmit = canTransmit && allowed; // PTT held out of band without a MARS mod: the radio refuses (OUT OF BAND).
            // Keyed up, the radio hears nothing (it is not a repeater); a commercial radio on a blank position hears nothing either.
            this.canReceive = canReceive && !this.canTransmit && (!commercial || channel != null);
            this.on = canReceive; // The argument: the radio's power switch.
            this.crystal = VHFHandheldItem.crystalOf(item);
            this.itemLocation = itemLocation;
            this.gain = gain;
            this.micGain = micGain;
        }

        /** True if the radio is switched on (whether it is receiving or sending). */
        boolean powered() {
            return canReceive || canTransmit;
        }

        /** True if APRS bursts stay out of this radio's speaker (its module is muted). */
        boolean aprsMuted() {
            return aprs != null && aprs.mute();
        }

        public SynchronousRadioState(ItemStack item, IVHFHandheldCapability cap, HandheldLocation itemLocation, float frequency) {
            this(item, cap.isPowered(), cap.isPowered() && cap.isPTTDown(), frequency, itemLocation, cap.getGain(), cap.getMicGain(), cap.getCtcssTone(), cap.getOffsetHz(), cap.getRxTone());
        }

        /**
         * Where this radio transmits: its frequency plus the repeater offset, kept inside 2m (or, tuned out of 2m, inside
         * what it tunes); on a commercial handheld, the channel's transmit frequency.
         */
        float transmitFrequency() {
            return txHz;
        }

        static float transmitFrequency(float frequency, int offsetHz) {
            return PlayerRadio.transmitFrequency(frequency, offsetHz);
        }

        static boolean handheldMayTransmit(ItemStack item, float txHz) {
            return PlayerRadio.handheldMayTransmit(item, txHz);
        }
    }

    /**
     * Where a handheld on {@code frequency} with repeater offset {@code offsetHz} transmits: kept inside 2m when the dial
     * is in 2m (as it always was), else inside what the handheld tunes ({@link com.arrl.radiocraft.common.radio.BandEdges}).
     */
    public static float transmitFrequency(float frequency, int offsetHz) {
        Band band = Band.getBand("2m");
        float tx = frequency + offsetHz;
        if(band == null)
            return tx;
        if(band.contains(frequency))
            return Math.max(band.minFrequency(), Math.min(band.maxFrequency(), tx));
        return Math.max(com.arrl.radiocraft.common.radio.BandEdges.tuneMin(band), Math.min(com.arrl.radiocraft.common.radio.BandEdges.tuneMax(band), tx));
    }

    /**
     * True if a handheld ({@code item}) may transmit on {@code txHz}: inside 2m, or anywhere it tunes with a MARS mod.
     * A commercial handheld transmits only on its channel (programmed, not receive only, inside its bands).
     */
    public static boolean handheldMayTransmit(ItemStack item, float txHz) {
        if(com.arrl.radiocraft.common.items.CommercialHandheldItem.is(item))
            return com.arrl.radiocraft.common.items.CommercialHandheldItem.mayTransmit(item);
        if(com.arrl.radiocraft.common.items.MarineHandheldItem.is(item)) // Any marine channel but weather and DSC.
            return com.arrl.radiocraft.common.items.MarineHandheldItem.mayTransmit(item);
        if(item.getItem() instanceof com.arrl.radiocraft.api.items.IHandheldRadio api) // Another mod's handheld decides.
            return api.mayTransmit(item, txHz, com.arrl.radiocraft.common.items.MarsModItem.isFitted(item));
        Band band = Band.getBand("2m");
        return band == null || com.arrl.radiocraft.common.radio.BandEdges.canTransmit(band, txHz, com.arrl.radiocraft.common.items.MarsModItem.isFitted(item));
    }

    /** True if the handheld's PTT would be refused where it is tuned (out of band, no MARS mod): it shows OUT OF BAND. */
    public static boolean handheldInhibited(ItemStack item, IVHFHandheldCapability cap) {
        if(com.arrl.radiocraft.common.items.CommercialHandheldItem.is(item))
            return !com.arrl.radiocraft.common.items.CommercialHandheldItem.mayTransmit(item);
        if(com.arrl.radiocraft.common.items.MarineHandheldItem.is(item))
            return !com.arrl.radiocraft.common.items.MarineHandheldItem.mayTransmit(item);
        return !handheldMayTransmit(item, transmitFrequency(cap.getFrequencyHertz(), cap.getOffsetHz()));
    }

    /** The handheld's dial frequency moved by its crystal's drift (poor crystals only); each slot drifts on its own. */
    private static float tunedFrequency(Player player, ItemStack stack, IVHFHandheldCapability cap, int slot) {
        long seed = player.getUUID().getLeastSignificantBits() + slot * 7_919L;
        return (float)(cap.getFrequencyHertz() + VHFHandheldItem.crystalOf(stack).driftHz(player.level().getGameTime(), seed));
    }

    protected List<SynchronousRadioState> genHandheldStates(Player player) {

        Inventory playerInventory = player.getInventory();
        LinkedList<SynchronousRadioState> out = new LinkedList<>();

        //Add offhand first, so it goes before other radios on the hot bar, but after the held item
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof VHFHandheldItem) {
            IVHFHandheldCapability cap = offhand.getCapability(RadiocraftCapabilities.VHF_HANDHELDS);
            if(cap != null) out.add(new SynchronousRadioState(offhand, cap, HandheldLocation.HELD, tunedFrequency(player, offhand, cap, -1)));
        }

        for(int i=0; i<playerInventory.getContainerSize(); i++) {
            ItemStack itemStack = player.getInventory().getItem(i);
            if(itemStack.getItem() instanceof VHFHandheldItem) {
                IVHFHandheldCapability cap = itemStack.getCapability(RadiocraftCapabilities.VHF_HANDHELDS);
                if(cap != null) {
                    //if the current radio is the held item, put it before the offhand and other radios
                    //otherwise add the radio to the end of the list, so the order is held, then offhand, then all others
                    if (i == playerInventory.selected) {
                        out.addFirst(new SynchronousRadioState(itemStack, cap.isPowered(), cap.isPowered() && (cap.isPTTDown() || this.isUseHeld), tunedFrequency(player, itemStack, cap, i), HandheldLocation.HELD, cap.getGain(), cap.getMicGain(), cap.getCtcssTone(), cap.getOffsetHz(), cap.getRxTone()));
                    } else {
                        out.addLast(new SynchronousRadioState(itemStack, cap, Inventory.isHotbarSlot(i) ? HandheldLocation.HOT_BAR : HandheldLocation.BACKPACK, tunedFrequency(player, itemStack, cap, i)));
                    }
                }
            }
        }

        // Worn on the belt (Curios): heard like one in the inventory, keyed with the "talk on worn radio" key.
        int worn = 0;
        for(ItemStack itemStack : CuriosCompat.wornHandhelds(player)) {
            IVHFHandheldCapability cap = itemStack.getCapability(RadiocraftCapabilities.VHF_HANDHELDS);
            if(cap != null)
                out.addLast(new SynchronousRadioState(itemStack, cap.isPowered(), cap.isPowered() && (cap.isPTTDown() || this.wornPttHeld),
                        tunedFrequency(player, itemStack, cap, 1000 + worn++), HandheldLocation.HOT_BAR, cap.getGain(), cap.getMicGain(), cap.getCtcssTone(), cap.getOffsetHz(), cap.getRxTone()));
        }
        return out;
    }

    @Override
    public Vec3 getPos() {
        return this.voicePosition;
    }

    @Override
    public AntennaPos getAntennaPos() {
        return this.antennaPos.get();
    }

    @Override
    public IAntennaType<? extends AntennaData> getType() {
        return new RubberDuckyAntennaType();
    }

    @Override
    public AntennaData getData() {
        return new RubberDuckyAntennaData(0.155);
    }

    @Override
    public void transmitCWPacket(net.minecraft.server.level.ServerLevel level, Collection<CWBuffer> buffers, Band band, float frequencyHertz) {
        // Handheld doesn't have CW capability.
    }

    @Override
    public void receiveCWPacket(AntennaCWPacket packet) {
        // Handheld doesn't have CW capability.
    }

    @Override //TODO get rid of this
    public synchronized boolean isReceiving() {
        for(SynchronousRadioState state : radios) if(state.canReceive) return true;
        return false;
    }

    @Override
    public void setReceiving(boolean value) {

    }

    @Override
    public void transmitAudioPacket(ServerLevel level, short[] rawAudio, Band band, float frequencyHertz, UUID sourcePlayer) {
        transmitAudioPacket(level, rawAudio, band, frequencyHertz, sourcePlayer, 0.0F);
    }

    @Override
    public void transmitAudioPacket(ServerLevel level, short[] rawAudio, Band band, float frequencyHertz, UUID sourcePlayer, float ctcssTone) {
        AntennaNetwork network;
        synchronized (this) {
            network = this.network;
        }
        HandheldRadiation.voice(this, network, level, rawAudio, band, frequencyHertz, sourcePlayer, ctcssTone);
    }

    /** Voice at {@code power} times a standard handheld's strength (the marine handheld on 1 W). */
    @Override
    public void transmitAudioPacket(ServerLevel level, short[] rawAudio, Band band, float frequencyHertz, UUID sourcePlayer, float ctcssTone, float power) {
        AntennaNetwork network;
        synchronized (this) {
            network = this.network;
        }
        HandheldRadiation.voice(this, network, level, rawAudio, band, frequencyHertz, sourcePlayer, ctcssTone, power);
    }

    @Override //TODO get rid of this
    public synchronized boolean canTransmitVoice() {
        for(SynchronousRadioState state : radios) if(state.canTransmit) return true;
        return false;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean openChannel() {
        if(RadiocraftVoicePlugin.API == null)
            Radiocraft.LOGGER.error("VoiceChatServerApi is null, cannot open channel.");

        // You are supposed to use a _random_ uuid when making any audio channel, but there's a bug
        // where entity audio channels need to use the UUID of the entity they are attached to instead
        receiveChannel = RadiocraftVoicePlugin.API.createEntityAudioChannel(getPlayer().getUUID(), RadiocraftVoicePlugin.API.fromEntity(getPlayer()));
        if(receiveChannel == null) return false;
        receiveChannel.setDistance(16f);
//        receiveChannel.setCategory(RadiocraftVoicePlugin.handheldRadiosVolumeCategory.getId()); //TODO not currently working
//        receiveChannel = RadiocraftVoicePlugin.API.createEntityAudioChannel(UUID.randomUUID(), RadiocraftVoicePlugin.API.fromEntity(getPlayer()));
        return true;
    }

    // -------------------- DTMF --------------------

    /** Most keys queued at once (a whole code typed fast); keys past this are dropped. */
    private static final int DTMF_MAX_FRAMES = com.arrl.radiocraft.common.radio.voice.Dtmf.MAX_DIGITS * (com.arrl.radiocraft.common.radio.voice.Dtmf.TONE_FRAMES + com.arrl.radiocraft.common.radio.voice.Dtmf.GAP_FRAMES);
    private final ArrayDeque<short[]> dtmfFrames = new ArrayDeque<>(); // Server thread only.
    private float dtmfFrequency;
    private float dtmfCtcss;
    private volatile boolean sendingDtmf = false; // The mic is cut while the tones go out, as a real handheld does.

    /**
     * A key pressed on the DTMF page of the handheld in inventory slot {@code slot}: it keys up by itself and sends the
     * key's tones on its transmit frequency (repeater offset included) with its CTCSS tone. Server thread.
     */
    public void sendDtmf(int slot, char key) {
        Player player = getPlayer();
        if(player == null || !com.arrl.radiocraft.common.radio.voice.Dtmf.isKey(key) || dtmfFrames.size() >= DTMF_MAX_FRAMES)
            return;
        ItemStack stack = player.getInventory().getItem(slot);
        IVHFHandheldCapability cap = stack.getCapability(RadiocraftCapabilities.VHF_HANDHELDS);
        if(cap == null || !cap.isPowered() || VHFHandheldItem.isChannelized(stack))
            return; // The commercial and marine handhelds have no keypad.
        dtmfFrequency = new SynchronousRadioState(stack, cap, HandheldLocation.HELD, tunedFrequency(player, stack, cap, slot)).transmitFrequency();
        if(!SynchronousRadioState.handheldMayTransmit(stack, dtmfFrequency))
            return; // Out of band without a MARS mod: no tones either.
        dtmfCtcss = cap.getCtcssTone();
        dtmfFrames.addAll(com.arrl.radiocraft.common.radio.voice.Dtmf.frames(key));
        sendingDtmf = true;
        com.arrl.radiocraft.common.moderation.ModerationHooks.dtmfQueued(this, String.valueOf(key));
    }

    /** True while DTMF tones are going out or waiting to. */
    public boolean isSendingDtmf() {
        return sendingDtmf;
    }

    /** Sends the queued DTMF frames, 2.5 per tick (20 ms each). */
    private void tickDtmf(Player player) {
        if(dtmfFrames.isEmpty()) {
            sendingDtmf = false;
            return;
        }
        if(!(player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel))
            return;
        int frames = serverLevel.getGameTime() % 2 == 0 ? 3 : 2;
        var was = com.arrl.radiocraft.common.moderation.ModerationHooks.push(com.arrl.radiocraft.common.moderation.ModerationHooks.Tag.dtmf(this));
        try {
            for(int i = 0; i < frames && !dtmfFrames.isEmpty(); i++)
                transmitAudioPacket(() -> serverLevel, dtmfFrames.poll(), Band.getBand("2m"), dtmfFrequency, player.getUUID(), dtmfCtcss);
        }
        finally {
            com.arrl.radiocraft.common.moderation.ModerationHooks.pop(was);
        }
    }

    // -------------------- APRS --------------------

    /** The modem of the APRS modules in the holder's handhelds (made in the constructor: its voice id is the player's). */
    private final HandheldTnc tnc;

    /** The holder's handhelds, as the modem sees them. */
    private final class TncHost implements HandheldTnc.Host {
        @Override
        public List<HandheldTnc.Module> modules() {
            List<HandheldTnc.Module> out = new ArrayList<>();
            for(SynchronousRadioState state : radios)
                if(state.aprs != null && state.powered())
                    out.add(new HandheldTnc.Module(state.item, state.aprs, state.canReceive));
            return out;
        }

        @Override
        public String callsign() {
            Player player = getPlayer();
            return player == null ? "" : callsignOf(player);
        }

        @Override
        public BlockPos position() {
            Player player = getPlayer();
            return player == null ? BlockPos.ZERO : player.blockPosition();
        }

        @Override
        public void burst(net.minecraft.server.level.ServerLevel level, short[] frame, float frequency, UUID voiceId) {
            transmitAudioPacket(() -> level, frame, HandheldTnc.band(), frequency, voiceId, 0.0F);
        }

        @Override
        public void radiate(net.minecraft.server.level.ServerLevel level, TncPacket packet, float frequency) {
            transmitDataPacket(level, packet, HandheldTnc.band(), frequency);
        }

        @Override
        public void messageArrived() {
            if(getPlayer() instanceof net.minecraft.server.level.ServerPlayer serverPlayer)
                serverPlayer.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1.5F);
        }
    }

    /** The frequency the APRS module works on, its own receiver whatever the handheld is tuned to. */
    public static float aprsFrequency() {
        return HandheldTnc.frequency();
    }

    /** The holder's callsign as APRS sends it, empty if they have none. */
    private static String callsignOf(Player player) {
        if(player.getServer() == null)
            return "";
        String callsign = com.arrl.radiocraft.common.radio.Callsigns.playerCallsign(player.getServer(), player.getUUID());
        return callsign == null ? "" : TncPacket.sanitizeCallsign(callsign);
    }

    /**
     * The holder pressed SEND on the APRS page of the handheld in inventory slot {@code slot}: {@code text} goes to
     * {@code to} ("ALL" for everyone) and is logged on that handheld. Server thread.
     */
    public void sendAprsMessage(int slot, String to, String text) {
        Player player = getPlayer();
        if(player == null || !(player.level() instanceof net.minecraft.server.level.ServerLevel level))
            return;
        ItemStack stack = player.getInventory().getItem(slot);
        IVHFHandheldCapability cap = stack.getCapability(RadiocraftCapabilities.VHF_HANDHELDS);
        if(cap != null && cap.isPowered())
            tnc.sendMessage(stack, to, text, level);
    }

    /** Keeps the modules' copy of the holder's callsign current (their screens show it), beacons, and sends bursts. */
    private void tickAprs(Player player) {
        if(!(player.level() instanceof net.minecraft.server.level.ServerLevel level))
            return;
        if(level.getGameTime() % 20L == 0L) {
            String call = callsignOf(player);
            for(SynchronousRadioState state : radios)
                if(state.aprs != null && !state.aprs.callsign().equals(call))
                    state.item.set(RadiocraftDataComponent.HANDHELD_APRS.value(), state.aprs.withCallsign(call));
        }
        if(!sendingDtmf)
            tnc.tick(level);
    }

    /** Sends a packet from the APRS module to every antenna in reach, at the strength the handheld's voice would have. */
    @Override
    public void transmitDataPacket(net.minecraft.server.level.ServerLevel level, TncPacket payload, Band band, float frequencyHertz) {
        HandheldRadiation.data(this, this.network, level, payload, band, frequencyHertz);
    }

    /**
     * A packet heard: a distress alert goes to the commercial handhelds' beacon receivers ({@link #receiveBeacon});
     * anything else to the holder's modules, which take it if it is on the APRS frequency and copies. Server thread.
     */
    @Override
    public void receiveDataPacket(AntennaDataPacket packet) {
        Player player = getPlayer();
        if(player == null || !(player.level() instanceof net.minecraft.server.level.ServerLevel level))
            return;
        com.arrl.radiocraft.common.radio.distress.DistressAlert alert = com.arrl.radiocraft.common.radio.distress.DistressPackets.alert(packet.getPayload());
        if(alert != null) {
            receiveBeacon(packet, alert, player);
            return;
        }
        if(!sendingDtmf && tnc.receive(packet, level))
            com.arrl.radiocraft.common.moderation.ModerationHooks.heard(packet, this, level, player.blockPosition(), player, packet.getStrength());
    }

    /**
     * The built-in beacon receiver of each commercial VHF handheld the player carries (2026-11-11, maintainer: "always
     * listening but dormant", as the mobile's): a beacon alert on 161.975 MHz is decoded whatever channel the radio is
     * on, if it is switched on and not keyed up, and the burst is as strong as any packet a handheld decodes (the APRS
     * module's rule). The alert goes on the item ({@link com.arrl.radiocraft.common.items.CommercialHandheldItem#hearBeacon})
     * for its screen; a new one sounds the alarm to the holder. The holder's own beacon is not news to them. DSC is for
     * marine radios. Server thread.
     */
    private void receiveBeacon(AntennaDataPacket packet, com.arrl.radiocraft.common.radio.distress.DistressAlert alert, Player player) {
        if(alert.isDsc() || sendingDtmf || !com.arrl.radiocraft.common.radio.distress.DistressPackets.isBeacon(packet.getFrequency()))
            return;
        if(alert.owner().equals(player.getGameProfile().getName()))
            return;
        if(!com.arrl.radiocraft.common.blockentities.radio.RadioBlockEntity.decodes(packet.getStrength(), RadiocraftServerConfig.VHF_NOISE_FLOOR.get()))
            return;
        boolean alarm = false;
        for(SynchronousRadioState state : radios)
            if(state.commercial && state.on && !state.canTransmit && com.arrl.radiocraft.common.items.CommercialHandheldItem.hearsBeacons(state.item))
                alarm |= com.arrl.radiocraft.common.items.CommercialHandheldItem.hearBeacon(state.item, alert) == com.arrl.radiocraft.common.radio.distress.HandheldDistress.Change.NEW;
        if(alarm && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)
            serverPlayer.playNotifySound(com.arrl.radiocraft.common.init.RadiocraftSoundEvents.DSC_ALARM.get(), net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    @Override
    public void acceptVoicePacket(ServerLevel level, short[] rawAudio, UUID sourcePlayer) {
        if(sendingDtmf || tnc.isSending())
            return; // The tones have the transmitter.
        LinkedList<SynchronousRadioState> currentlyTransmitting = new LinkedList<>();
        synchronized (this){
            for(SynchronousRadioState radio : radios) if(radio.canTransmit) currentlyTransmitting.add(radio);
        }
        if(!currentlyTransmitting.isEmpty()) // Operators listening in (/radio moderateall).
            com.arrl.radiocraft.common.radio.voice.RadioModeration.voice(level, sourcePlayer, rawAudio, currentlyTransmitting.getFirst().transmitFrequency());
        for(SynchronousRadioState radio : currentlyTransmitting) {    
            short[] audio = rawAudio.clone();
            for (int i = 0; i < audio.length; i++) {
                audio[i] = (short)Math.round(audio[i] * radio.micGain);
            }
            if(radio.commercial) // The unit ID: an MDC burst over the start of each analog key-up (digital carries it in the data).
                audio = mdcSender.frame(audio, radio.txMode.digital() ? 0 : radio.txMode.unitId(), System.nanoTime());
            // Its own band (a commercial radio's is commercial VHF, so it is in band), and its channel's mode.
            com.arrl.radiocraft.common.radio.voice.DigitalVoice.Mode was = com.arrl.radiocraft.common.radio.voice.DigitalVoice.push(radio.txMode);
            try {
                transmitAudioPacket(level, audio, radio.txBand, radio.transmitFrequency(), sourcePlayer, radio.ctcssTone, radio.txPower);
            }
            finally {
                com.arrl.radiocraft.common.radio.voice.DigitalVoice.pop(was);
            }
        }
    }

    @Override
    public void receiveAudioPacket(AntennaVoicePacket packet) {
        if (this.isReceiving()) {
            receive(packet);
        }
    }

    /**
     * How loud the handheld's speaker plays at volume {@code gain} (1 is 100%): an audio taper, as a real volume control
     * has. Below 100% the level goes as the square of the setting, so each step down makes a real difference (10% is
     * a hundredth, -40 dB; 50% a quarter, -12 dB); 100% and above are as set.
     */
    public static double speakerLevel(float gain) {
        return gain >= 1.0F ? gain : (double)gain * gain;
    }

    private long digitalSeed = System.nanoTime() | 1L; // Under this object's lock (receive is synchronized).
    // The unit ID burst at each analog key-up of a commercial handheld (voice thread).
    private final com.arrl.radiocraft.common.radio.voice.MdcBurst.Sender mdcSender = new com.arrl.radiocraft.common.radio.voice.MdcBurst.Sender();
    // The last caller ID sent to the holder's display, and when (under this object's lock).
    private int callerSent = 0;
    private long callerSentNanos = Long.MIN_VALUE / 2;
    /** How often a caller still talking is sent to the display again, ns. */
    private static final long CALLER_REPEAT_NANOS = 1_500_000_000L;

    private long nextDigitalSeed() {
        digitalSeed = digitalSeed * 6364136223846793005L + 1442695040888963407L;
        return digitalSeed;
    }

    /** How long splatter from a signal just off frequency is remembered: a few 20 ms voice frames. */
    private static final long ADJACENT_QRM_HOLD_NANOS = 100_000_000L;
    private double adjacentQrm = 0.0D;
    private long adjacentQrmNanos = Long.MIN_VALUE / 2;
    private final com.arrl.radiocraft.common.radio.voice.SquelchTail squelchTail = new com.arrl.radiocraft.common.radio.voice.SquelchTail();
    // Marine dual watch: when channel 16 was last heard (it mutes the working channel for a moment after).
    private final com.arrl.radiocraft.common.radio.marine.MarineRadioState.PriorityWatch priorityWatch = new com.arrl.radiocraft.common.radio.marine.MarineRadioState.PriorityWatch();

    @Override
    public synchronized void receive(AntennaVoicePacket antennaPacket) {
        if(sendingDtmf || tnc.isSending())
            return; // The transmitter is keyed for the tones: the receiver hears nothing.
        boolean dataBurst = com.arrl.radiocraft.common.radio.voice.Afsk.isDataSource(antennaPacket.getSourcePlayer());
        if(this.isReceiving()) {

            Player player = getPlayer();

            if(receiveChannel == null)
                if (!openChannel()) return;

            if(receiveChannel.getEntity().getEntity() != player){
                receiveChannel.flush();
                receiveChannel.updateEntity(RadiocraftVoicePlugin.API.fromEntity(player));
            }

            float packetFrequency = antennaPacket.getFrequency();
            double packetStrength = antennaPacket.getStrength();

            //TODO make muffled sounding when not on hotbar (via low pass or the like, not just volume reduction)
            boolean isHeld = false;
            boolean shouldRecieve = false;
            float gain = 1.0f;
            double detuneStrength = 0.0D; // Best of the handhelds that hear it (FM: up to 2 kHz off, weaker).
            CrystalQuality crystal = CrystalQuality.GOOD; // That handheld's crystal, for its receiver noise.
            double qrm = 0.0D; // Splatter it puts on the handhelds it is only near (3-10 kHz or one channel step off).
            com.arrl.radiocraft.common.radio.voice.DigitalVoice.Decoder decoder = null; // That handheld's digital decoder, null if analog.
            SynchronousRadioState best = null; // The handheld that hears it best.
            boolean heardPriority = false; // A marine handheld on dual watch heard it on channel 16.
            long receivedNanos = System.nanoTime();
            for(SynchronousRadioState state : this.radios) {
                if(state.canReceive && !(dataBurst && state.aprsMuted())) {
                    Detuning.Effect effect = Detuning.fm(state.frequency, packetFrequency, state.channelStep, antennaPacket.getSplatterReach());
                    if(state.watchHz > 0.0f) { // Marine dual watch: channel 16 as well, and 16 holds the receiver while it is busy.
                        Detuning.Effect sixteen = Detuning.fm(state.watchHz, packetFrequency, state.channelStep, antennaPacket.getSplatterReach());
                        if(sixteen.audible()) {
                            effect = sixteen;
                            heardPriority = true;
                        }
                        else if(effect.audible() && priorityWatch.prioritySpeaking(receivedNanos))
                            continue;
                    }
                    if(effect.audible() && !Ctcss.opens(state.rxTone, antennaPacket.getCtcssTone()))
                        continue; // Tone squelch: not this radio's tone.
                    if(effect.audible()) {
                        shouldRecieve = true;
                        if(effect.strength() > detuneStrength) {
                            crystal = state.crystal;
                            decoder = state.decoder;
                            best = state;
                        }
                        detuneStrength = Math.max(detuneStrength, effect.strength());
                        if(state.itemLocation == HandheldLocation.HELD) {
                            isHeld = true;
                        }
                    }
                    else
                        qrm = Math.max(qrm, effect.qrm());
                }
            }
            if(best != null)
                gain = best.gain; // The handheld that hears it plays it, at its own volume (2026-11-21: was the last one carried).

            if(shouldRecieve && heardPriority)
                priorityWatch.heardPriority(receivedNanos);
            if(!shouldRecieve) { // FM squelch stays shut; remember the splatter for the signal that is on frequency.
                if(qrm > 0.0D) {
                    adjacentQrm = qrm * packetStrength;
                    adjacentQrmNanos = System.nanoTime();
                }
                return;
            }
            packetStrength *= detuneStrength;
            // Digital voice: clean, scrambled without the key, a buzz on a ham handheld, or nothing below the cliff.
            com.arrl.radiocraft.common.radio.voice.DigitalVoice.Reception reception = com.arrl.radiocraft.common.radio.voice.DigitalVoice.receive(decoder, antennaPacket.getVoiceMode(), packetStrength);
            if(reception == com.arrl.radiocraft.common.radio.voice.DigitalVoice.Reception.DROPPED)
                return;
            if(best != null && best.commercial) // A commercial handheld reads the caller's unit ID for its display.
                callerHeard(player, best.frequency, com.arrl.radiocraft.common.radio.voice.DigitalVoice.unitHeard(antennaPacket.getVoiceMode(), reception));
            short[] heardAudio = com.arrl.radiocraft.common.radio.voice.DigitalVoice.render(reception, antennaPacket.getRawAudio(), packetStrength, nextDigitalSeed());
            AntennaPos heardAt = getAntennaPos();
            com.arrl.radiocraft.common.moderation.ModerationHooks.heard(antennaPacket, this, heardAt == null ? null : heardAt.level(), heardAt == null ? null : heardAt.position(),
                    player, packetStrength); // The holder heard it: a hearer of the logged transmission.
            double splatter = System.nanoTime() - adjacentQrmNanos <= ADJACENT_QRM_HOLD_NANOS ? Detuning.splatterOn(1.0D, adjacentQrm, packetStrength) : 0.0D;

            // FM receiver: AGC against the receiver's own noise, voice band, overdrive; aurora rasp beyond line of sight.
            AntennaPos source = antennaPacket.getSource() == null ? null : antennaPacket.getSource().getAntennaPos();
            AntennaPos here = getAntennaPos();
            boolean beyondLos = source != null && here != null && !com.arrl.radiocraft.common.radio.BandUtils.everywhere(here.level()) && antennaPacket.getBand() != null
                    && source.world().distSqr(here.world()) > (double)antennaPacket.getBand().losRange() * antennaPacket.getBand().losRange();
            // FM: full volume however weak the signal; it fades into hiss and dropouts instead (RadioVoiceProcessor#fmFade).
            double level = (isHeld ? 1.0D : 0.5D) * speakerLevel(gain);
            long now = System.nanoTime();
            List<com.arrl.radiocraft.common.radio.voice.VoiceMix.Signal> slot = aligner.offer(new com.arrl.radiocraft.common.radio.voice.VoiceMix.Signal(
                    com.arrl.radiocraft.common.radio.voice.VoiceMix.key(antennaPacket.getSourcePlayer(), antennaPacket.getSource()), antennaPacket.getSourcePlayer(),
                    heardAudio, level, beyondLos ? 1.0D : 0.0D, 0.0D, 0.0D, splatter, reception.digitalAudio() ? -1.0D : packetStrength), now);
            if(slot.isEmpty())
                return; // Another station leads: this frame goes out mixed with its next one.
            com.arrl.radiocraft.common.radio.voice.VoiceMix.Mixed mixed = renderer.render(slot,
                    com.arrl.radiocraft.common.radio.voice.SpeakerKind.BUILT_IN.apply(RadioVoiceProcessor.currentSettings()), 1.0D, now);
            short[] rawAudio = mixed.pcm();
            long runningTotal = 0;
            for(short sample : rawAudio)
                runningTotal += (long)sample * sample;

            //TODO rework receiving to be per handheld, when frequency support is added
            for(SynchronousRadioState state : this.radios) {
                if(state.canReceive && !(dataBurst && state.aprsMuted()) && hears(state, packetFrequency) && Ctcss.opens(state.rxTone, antennaPacket.getCtcssTone())) {
                    state.runningSampleCount += rawAudio.length;
                    state.runningSampleSum += runningTotal;
                    state.carrier = Math.max(state.carrier, (float)Math.max(0.001D, Math.min(1.0D, packetStrength)));
                }
            }

            receiveChannel.send(encoder().encode(rawAudio));
            if(mixed.loudest().fm()) // Digital has no squelch tail.
                squelchTail.heard(mixed.loudest().fmSignal(), mixed.loudest().level(), mixed.loudest().source(), now);
        }
    }

    /**
     * A commercial handheld on {@code rxHz} heard unit {@code unit} (0: none): the holder's display is told, when the
     * unit changes and again every {@link #CALLER_REPEAT_NANOS} while it talks. Voice thread; the packet goes out on
     * the server thread.
     */
    private void callerHeard(Player player, float rxHz, int unit) {
        if(unit <= 0 || !(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer))
            return;
        long now = System.nanoTime();
        if(unit == callerSent && now - callerSentNanos < CALLER_REPEAT_NANOS)
            return;
        callerSent = unit;
        callerSentNanos = now;
        lastCallerHeard = unit;
        net.minecraft.server.MinecraftServer server = serverPlayer.getServer();
        if(server != null)
            server.execute(() -> com.arrl.radiocraft.common.network.clientbound.CCallerIdPacket.send(serverPlayer, rxHz, unit));
    }

    private volatile int lastCallerHeard = 0;

    /** The unit ID this player's commercial handheld last read off a transmission (0 if none), for tests and debug. */
    public int getLastCallerHeard() {
        return lastCallerHeard;
    }

    /** True if handheld {@code state} is on {@code packetFrequency}: its channel, or channel 16 on marine dual watch. */
    private static boolean hears(SynchronousRadioState state, float packetFrequency) {
        return Detuning.fm(state.frequency, packetFrequency, state.channelStep).audible()
                || state.watchHz > 0.0f && Detuning.fm(state.watchHz, packetFrequency, state.channelStep).audible();
    }

    /** The squelch tail once a signal drops: a short burst of static through the handheld. Server thread, each tick. */
    private synchronized void tickSquelchTail(long gameTime) {
        List<short[]> frames = squelchTail.drain(System.nanoTime(), gameTime % 2 == 0 ? 3 : 2);
        if(frames.isEmpty() || receiveChannel == null || RadiocraftVoicePlugin.API == null || !isReceiving())
            return;
        de.maxhenkel.voicechat.api.opus.OpusEncoder encoder = encoder();
        for(short[] frame : frames)
            receiveChannel.send(encoder.encode(frame));
    }

    private de.maxhenkel.voicechat.api.opus.OpusEncoder encoder() {
        if(encoder == null)
            encoder = RadiocraftVoicePlugin.API.createEncoder();
        return encoder;
    }

    /** Lets go of the handheld's Opus encoder (the player left); a new one is made if it plays again. */
    public synchronized void closeAudio() {
        if(encoder != null) {
            encoder.close();
            encoder = null;
        }
    }

    public void setNetwork(AntennaNetwork network) {
        if(this.network != null)
            this.network.removeAntenna(this);
        network.addAntenna(this);
        this.network = network;
    }

    public void tick() {
        Player player = getPlayer();
        if(player != null) {
            tickSquelchTail(player.level().getGameTime());
            tickDtmf(player);
            tickAprs(player);
        }
        List<SynchronousRadioState> radios = player == null ? Collections.emptyList() : genHandheldStates(player);
        List<SynchronousRadioState> lastTickRadios;

        synchronized (this) {
            lastTickRadios = this.radios;
            this.radios = radios;

            if (radios.isEmpty()) {
                this.voicePosition = null;
                this.voiceLevel = null;
                this.antennaPos.set(null);
                this.yagiAim = null;
            } else {
                this.voicePosition = player.getEyePosition();
                this.voiceLevel = player.level();
                this.antennaPos.set(new AntennaPos(player.blockPosition(), player.level()));
                this.indoors = com.arrl.radiocraft.common.radio.terrain.TerrainPropagation.isIndoors(player.level(), BlockPos.containing(player.getEyePosition()));
                this.yagiAim = player.getOffhandItem().is(com.arrl.radiocraft.common.init.RadiocraftItems.HANDHELD_YAGI.get())
                        ? new double[] { com.arrl.radiocraft.common.radio.satellite.HandheldYagiAim.bearingOfYaw(player.getYHeadRot()),
                                com.arrl.radiocraft.common.radio.satellite.HandheldYagiAim.elevationOfPitch(player.getXRot()) }
                        : null;
            }
        }

        for(SynchronousRadioState state : lastTickRadios) if(state.item != null){
            IVHFHandheldCapability cap = state.item.getCapability(RadiocraftCapabilities.VHF_HANDHELDS);
            if(cap != null) {
                // FM: the carrier, not how loud its audio is (a quiet carrier lights RX too; 2026-11-15).
                cap.setReceiveStrength(state.runningSampleCount == 0 ? 0f : state.carrier);
            }
        }
    }
}
