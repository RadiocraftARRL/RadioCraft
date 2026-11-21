package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.api.antenna.IAntennaPacket;
import com.arrl.radiocraft.common.init.RadiocraftAntennaTypes;
import com.arrl.radiocraft.common.radio.Band;
import com.arrl.radiocraft.common.radio.antenna.AntennaVoicePacket;
import com.arrl.radiocraft.common.radio.antenna.StaticAntenna;
import com.arrl.radiocraft.common.radio.antenna.data.AntennaData;
import com.arrl.radiocraft.common.radio.antenna.data.SatelliteDishAntennaData;
import com.arrl.radiocraft.common.radio.antenna.data.YagiAntennaData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Locale;
import java.util.UUID;

/**
 * A yagi or dish hears best from where it points, as it sends best that way (2026-11-21: receive had the two ends
 * swapped, so a yagi aimed at a station heard it at a tenth and heard best from behind).
 */
@GameTestHolder(Radiocraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class DirectionalAntennaGameTests {

    private static final float F_2M = 146_520_000.0F;

    /** How well {@code antenna} hears a J-pole {@code distance} blocks to its {@code side}. */
    private static <T extends AntennaData> double hears(GameTestHelper helper, StaticAntenna<T> antenna, Direction side, int distance) {
        BlockPos at = antenna.getAntennaPos().position();
        StaticAntenna<?> sender = new StaticAntenna<>(RadiocraftAntennaTypes.J_POLE, at.relative(side, distance), helper.getLevel());
        IAntennaPacket packet = new AntennaVoicePacket(() -> helper.getLevel(), new short[960], Band.getBand(F_2M), F_2M, 1.0D, sender, UUID.randomUUID());
        return antenna.type.getReceiveEfficiency(packet, antenna.data, at);
    }

    /** How well {@code antenna} sends to a spot {@code distance} blocks to its {@code side}. */
    private static <T extends AntennaData> double sends(GameTestHelper helper, StaticAntenna<T> antenna, Direction side, int distance) {
        BlockPos at = antenna.getAntennaPos().position();
        IAntennaPacket packet = new AntennaVoicePacket(() -> helper.getLevel(), new short[960], Band.getBand(F_2M), F_2M, 1.0D, antenna, UUID.randomUUID());
        return antenna.type.getTransmitEfficiency(packet, antenna.data, at.relative(side, distance), false);
    }

    private static void assertBeamsNorth(GameTestHelper helper, StaticAntenna<?> antenna, String name) {
        double frontRx = hears(helper, antenna, Direction.NORTH, 60), backRx = hears(helper, antenna, Direction.SOUTH, 60);
        double frontTx = sends(helper, antenna, Direction.NORTH, 60), backTx = sends(helper, antenna, Direction.SOUTH, 60);
        helper.assertTrue(frontRx > backRx * 5.0D, String.format(Locale.ROOT, "%s hears %.4f in front, %.4f behind", name, frontRx, backRx));
        helper.assertTrue(frontTx > backTx * 5.0D, String.format(Locale.ROOT, "%s sends %.4f in front, %.4f behind", name, frontTx, backTx));
        helper.assertTrue(Math.abs(frontRx / backRx - frontTx / backTx) < 0.01D * (frontTx / backTx),
                String.format(Locale.ROOT, "%s: receive beam %.2f to 1, transmit %.2f to 1", name, frontRx / backRx, frontTx / backTx));
    }

    @GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 100)
    public static void yagiHearsBestWhereItPoints(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        assertBeamsNorth(helper, new StaticAntenna<>(RadiocraftAntennaTypes.YAGI, at, helper.getLevel(), new YagiAntennaData(0.0D)), "Yagi");
        helper.succeed();
    }

    @GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 100)
    public static void dishHearsBestWhereItPoints(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        assertBeamsNorth(helper, new StaticAntenna<>(RadiocraftAntennaTypes.SATELLITE_DISH, at, helper.getLevel(), new SatelliteDishAntennaData(Direction.NORTH)), "Dish");
        helper.succeed();
    }
}
