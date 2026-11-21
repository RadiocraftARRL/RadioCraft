package com.arrl.radiocraft.common.radio.antenna.types;

import com.arrl.radiocraft.api.antenna.IAntennaPacket;
import com.arrl.radiocraft.common.radio.antenna.data.AntennaData;
import com.arrl.radiocraft.compat.sable.Sublevels;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

public abstract class DirectionalAntennaType<T extends AntennaData> extends NonDirectionalAntennaType<T> {

    protected DirectionalAntennaType(ResourceLocation id, double receiveGainDbi, double transmitGainDbi, double los, double skip) {
        super(id, receiveGainDbi, transmitGainDbi, los, skip);
    }

    @Override
    public double getTransmitEfficiency(IAntennaPacket packet, T data, BlockPos destination, boolean isCW) {
        double base = super.getTransmitEfficiency(packet, data, destination, isCW);
        com.arrl.radiocraft.api.antenna.IAntenna.AntennaPos at = sourcePos(packet);
        if(at == null)
            return 0.0D; // The sender went away mid-broadcast.
        BlockPos from = at.position();
        // The far end as seen from this antenna's own block grid, so the pattern turns with a Sable ship it is on.
        return base * getDirectionalEfficiency(data, from, Sublevels.inFrameOf(packet.getLevel(), from, destination));
    }

    @Override
    public double getReceiveEfficiency(IAntennaPacket packet, T data, BlockPos pos) {
        double base = super.getReceiveEfficiency(packet, data, pos);
        com.arrl.radiocraft.api.antenna.IAntenna.AntennaPos at = sourcePos(packet);
        if(at == null)
            return 0.0D; // The sender went away mid-broadcast.
        BlockPos from = Sublevels.inFrameOf(packet.getLevel(), pos, at.position());
        // This antenna first, then the far end, as on transmit: the pattern is the same both ways. (Before 2026-11-21
        // the two were swapped here, so a yagi or dish heard best from behind.)
        return base * getDirectionalEfficiency(data, pos, from);
    }

    /**
     * How well this antenna works towards the far end, sending or receiving (an antenna's pattern is the same both ways).
     *
     * @param data Data object belonging to this antenna.
     * @param from This antenna's position.
     * @param to The far end's position.
     */
    public abstract double getDirectionalEfficiency(T data, BlockPos from, BlockPos to);

    /** NVIS straight up (2026-11-20). */
    @Override
    public double nvisShare(double height, double wavelength) {
        return com.arrl.radiocraft.common.radio.Nvis.BEAM_SHARE;
    }

}
