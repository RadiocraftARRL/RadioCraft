package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.api.antenna.IAntennaPacket;
import com.arrl.radiocraft.common.init.RadiocraftAntennaTypes;
import com.arrl.radiocraft.common.radio.Band;
import com.arrl.radiocraft.common.radio.BandUtils;
import com.arrl.radiocraft.common.radio.antenna.AntennaVoicePacket;
import com.arrl.radiocraft.common.radio.antenna.StaticAntenna;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Locale;
import java.util.UUID;

/** In the End every radio hears every other one there, at any distance, as if next door (2026-11-21). */
@GameTestHolder(Radiocraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class EndRadioGameTests {

    private static final float F_2M = 146_520_000.0F;

    private static double strength(ServerLevel level, BlockPos from, BlockPos to) {
        StaticAntenna<?> sender = new StaticAntenna<>(RadiocraftAntennaTypes.J_POLE, from, level);
        IAntennaPacket packet = new AntennaVoicePacket(() -> level, new short[960], Band.getBand(F_2M), F_2M, 1.0D, sender, UUID.randomUUID());
        return RadiocraftAntennaTypes.J_POLE.getTransmitEfficiency(packet, new com.arrl.radiocraft.common.radio.antenna.data.EmptyAntennaData(), to, false);
    }

    @GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 100)
    public static void theEndReachesEverywhere(GameTestHelper helper) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        helper.assertTrue(end != null, "No End on the test server");
        BlockPos from = new BlockPos(0, 64, 0), near = new BlockPos(10, 64, 0), far = new BlockPos(40_000, 64, 0);
        helper.assertFalse(BandUtils.outOfReach(Band.getBand(F_2M), end, from, far), "40,000 blocks is out of reach in the End");
        helper.assertTrue(BandUtils.outOfReach(Band.getBand(F_2M), helper.getLevel(), from, far), "40,000 blocks is in reach in the Overworld");
        double nearEnd = strength(end, from, near), farEnd = strength(end, from, far);
        helper.assertTrue(farEnd > 0.0D && Math.abs(farEnd - nearEnd) < 1.0E-9D,
                String.format(Locale.ROOT, "End: %.4f at 10 blocks, %.4f at 40,000", nearEnd, farEnd));
        helper.assertTrue(strength(helper.getLevel(), from, far) == 0.0D, "40,000 blocks reaches in the Overworld");
        helper.succeed();
    }
}
