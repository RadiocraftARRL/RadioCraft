package com.arrl.radiocraft.common.radio.antenna.types;

import com.arrl.radiocraft.api.antenna.IAntenna;
import com.arrl.radiocraft.api.antenna.IAntennaPacket;
import com.arrl.radiocraft.api.antenna.IAntennaType;
import com.arrl.radiocraft.common.radio.Band;
import com.arrl.radiocraft.common.radio.BandUtils;
import com.arrl.radiocraft.common.radio.SkipPath;
import com.arrl.radiocraft.common.radio.antenna.data.AntennaData;
import com.arrl.radiocraft.common.radio.solar.Aurora;
import com.arrl.radiocraft.common.radio.solar.SporadicE;
import com.arrl.radiocraft.common.radio.solar.SolarEventManager;
import com.arrl.radiocraft.common.radio.terrain.TerrainPropagation;
import com.arrl.radiocraft.compat.sable.Sublevels;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public abstract class NonDirectionalAntennaType<T extends AntennaData> implements IAntennaType<T> {

    private static final double CW_RANGE_MULTIPLIER = 1.5D;

    private final ResourceLocation id;
    private final double los;
    private final double skip;
    private final double receiveGainDbi;
    private final double transmitGainDbi;
    private final double receiveGainLinear;
    private final double transmitGainLinear;

    protected NonDirectionalAntennaType(ResourceLocation id, double receiveGainDbi, double transmitGainDbi, double los, double skip) {
        this.id = id;
        this.los = los;
        this.skip = skip;
        this.receiveGainDbi = receiveGainDbi;
        this.transmitGainDbi = transmitGainDbi;
        this.receiveGainLinear = dbiToLinear(receiveGainDbi);
        this.transmitGainLinear = dbiToLinear(transmitGainDbi);
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public double getTransmitEfficiency(IAntennaPacket packet, T data, BlockPos destination, boolean isCW) {
        double distance = computeDistance(packet, destination);
        double adjustedDistance = modifyDistanceForTransmit(packet, data, destination, distance);
        double propagation = getPropagationStrength(packet, destination, adjustedDistance, isCW);
        return propagation * getTransmitGainLinear();
    }

    @Override
    public double getReceiveEfficiency(IAntennaPacket packet, T data, BlockPos pos) {
        return getReceiveGainLinear() * packet.getStrength();
    }

    protected double computeDistance(IAntennaPacket packet, BlockPos destination) {
        IAntenna.AntennaPos from = sourcePos(packet);
        if(from == null)
            return Double.POSITIVE_INFINITY; // The sender went away mid-broadcast: out of reach.
        return Math.sqrt(Sublevels.distSqr(packet.getLevel(), from.position(), destination));
    }

    /**
     * The sending antenna's position, read once; null when there is no sender or it has none any more. A mobile
     * radio's position is cleared on the server thread when it is put away, dropped or its player logs out, which can
     * happen while Simple Voice Chat's thread is still delivering its audio (2026-11-09).
     */
    protected static IAntenna.AntennaPos sourcePos(IAntennaPacket packet) {
        IAntenna source = packet.getSource();
        return source == null ? null : source.getAntennaPos();
    }

    protected double modifyDistanceForTransmit(IAntennaPacket packet, T data, BlockPos destination, double distance) {
        return distance;
    }

    protected double getPropagationStrength(IAntennaPacket packet, BlockPos destination, double distance, boolean isCW) {
        double effectiveDistance = isCW ? distance / CW_RANGE_MULTIPLIER : distance;
        Level level = packet.getLevel();
        IAntenna.AntennaPos from = sourcePos(packet);
        if(from == null || Double.isInfinite(distance))
            return 0.0D; // The sender went away mid-broadcast.
        if(BandUtils.everywhere(level))
            return packet.getBand() == null ? 0.0D : getLosEfficiency(); // The End (2026-11-21): as strong as next door, any distance, no terrain or weather.
        // Where both ends really are (either may be on a Sable ship), for solar weather, aurora and terrain.
        BlockPos source = from.world();
        destination = Sublevels.world(level, destination);
        // Solar weather only touches the sky wave: a poor or closed band weakens skip, line of sight is unchanged. An
        // aurora over either end costs HF a condition step, and lets VHF skip between two stations under it.
        Band band = packet.getBand();
        // Solar weather by day and by night, blended through sunrise and sunset (2026-11-18).
        double condition = SolarEventManager.skipMultiplier(level, band, source, destination);
        double skip = getSkipEfficiency() * condition;
        double reach = SolarEventManager.getReach(level, band);
        // Skip can hop more than once while the band is open (2026-11-18), each hop costing signal.
        int maxHops = SkipPath.maxHops(band, condition, reach);
        double hopLoss = SkipPath.hopLoss();
        // Line of sight reaches further from high ground (the radio horizon, 2026-11-18).
        double losScale = getLosRangeScale(band) * TerrainPropagation.horizonScale(packet, destination);
        double skipScale = getMaxSkipScale(band);
        double day = com.arrl.radiocraft.common.radio.DayCycle.dayness(level);
        double strength = BandUtils.getBaseStrength(band, effectiveDistance, getLosEfficiency(), skip, day, losScale, skipScale, reach, maxHops, hopLoss);
        // Terrain: hills in the way of line of sight, or for skip the horizon around either station at the angle each hop leaves at.
        if(strength > 0.0D && band != null) {
            boolean isSkip = effectiveDistance >= band.losRange() * losScale;
            int hops = 1;
            if(isSkip) {
                double[] window = BandUtils.skipWindow(band, day, skipScale, reach);
                if(window != null)
                    hops = Math.max(1, SkipPath.best(effectiveDistance, window[0], window[1], maxHops, hopLoss).count());
            }
            strength *= TerrainPropagation.factor(packet, destination, isSkip, hops);
        }
        // NVIS (2026-11-20): close in, a low wire's signal straight up comes down all round, over the hills.
        strength = Math.max(strength, nvisStrength(packet, level, band, source, destination, effectiveDistance, skip, day, skipScale, reach));
        return Math.max(strength, Math.max(Aurora.vhfStrength(level, packet.getBand(), source, destination, effectiveDistance),
                SporadicE.vhfStrength(level, packet.getBand(), effectiveDistance)));
    }

    /**
     * The NVIS signal ({@link com.arrl.radiocraft.common.radio.Nvis}) from {@code source} to {@code destination}
     * {@code distance} blocks away, terrain and the blocks round each end counted as for a steep skip hop; 0 where the
     * band is not returning straight down, out of range, in a dimension with no sky, or with NVIS off.
     */
    protected double nvisStrength(IAntennaPacket packet, Level level, Band band, BlockPos source, BlockPos destination, double distance,
                                  double skip, double day, double skipScale, double reach) {
        if(band == null || band.isVhf() || !com.arrl.radiocraft.RadiocraftServerConfig.NVIS_ENABLED.get()
                || !level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling())
            return 0.0D;
        double coverage = com.arrl.radiocraft.common.radio.Nvis.coverage(distance, com.arrl.radiocraft.RadiocraftServerConfig.NVIS_RANGE.get());
        if(coverage <= 0.0D)
            return 0.0D;
        double[] window = BandUtils.skipWindow(band, day, skipScale, reach);
        if(window == null || !com.arrl.radiocraft.common.radio.Nvis.opens(window[0], com.arrl.radiocraft.RadiocraftServerConfig.NVIS_MAX_WINDOW_START.get()))
            return 0.0D;
        double wavelength = BandUtils.getWavelengthMetersFromFrequencyHertz(packet.getFrequency());
        double strength = com.arrl.radiocraft.RadiocraftServerConfig.NVIS_STRENGTH.get() * skip * window[2] * coverage
                * nvisShare(nvisHeight(level, source), wavelength) * destinationNvisShare(packet.getDestination(), level, wavelength);
        if(!(strength > 0.0D))
            return 0.0D; // Not NaN either: Math.max would hand it on and silence the path.
        double through = strength * TerrainPropagation.factor(packet, destination, true, 1);
        return through > 0.0D ? through : 0.0D;
    }

    /**
     * Share of this antenna's signal going nearly straight up (NVIS) at {@code height} blocks above the ground on a band
     * of {@code wavelength} blocks: a vertical's or a whip's by default; wire antennas override it.
     */
    public double nvisShare(double height, double wavelength) {
        return com.arrl.radiocraft.common.radio.Nvis.VERTICAL_SHARE;
    }

    /** The receiving antenna's NVIS share: its type's at its height, a whip's for a handheld, all of it when unknown. */
    protected static double destinationNvisShare(IAntenna destination, Level level, double wavelength) {
        if(destination == null)
            return 1.0D;
        if(destination instanceof com.arrl.radiocraft.common.radio.antenna.StaticAntenna<?> antenna && antenna.type instanceof NonDirectionalAntennaType<?> type) {
            IAntenna.AntennaPos pos = antenna.getAntennaPos();
            return type.nvisShare(pos == null ? Double.NaN : nvisHeight(level, pos.world()), wavelength);
        }
        return com.arrl.radiocraft.common.radio.Nvis.VERTICAL_SHARE;
    }

    /** Blocks from the natural ground below up to an antenna at {@code pos}, from the terrain map; NaN where it is not known. */
    protected static double nvisHeight(Level level, BlockPos pos) {
        com.arrl.radiocraft.common.radio.terrain.TerrainAtlas atlas = TerrainPropagation.atlas(level);
        if(atlas == null)
            return Double.NaN;
        int surface = atlas.surface(pos.getX(), pos.getZ());
        return surface == com.arrl.radiocraft.common.radio.terrain.TerrainMath.UNKNOWN ? Double.NaN : pos.getY() + 1 - surface;
    }

    /** How far line of sight reaches on {@code band} with this antenna, as a share of the band's range. */
    protected double getLosRangeScale(Band band) {
        return 1.0D;
    }

    /** How far skip reaches on {@code band} with this antenna, as a share of the band's furthest skip. */
    protected double getMaxSkipScale(Band band) {
        return 1.0D;
    }

        protected double getLosEfficiency() {
        return los;
    }

    protected double getSkipEfficiency() {
        return skip;
    }

    public double getReceiveGainDbi() {
        return receiveGainDbi;
    }

    public double getTransmitGainDbi() {
        return transmitGainDbi;
    }

    public double getReceiveGainLinear() {
        return receiveGainLinear;
    }

    public double getTransmitGainLinear() {
        return transmitGainLinear;
    }

    private static double dbiToLinear(double dbi) {
        return Math.pow(10.0D, dbi / 10.0D);
    }

}
