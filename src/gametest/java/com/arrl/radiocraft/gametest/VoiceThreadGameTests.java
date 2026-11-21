package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.be_networks.network_objects.AntennaNetworkObject;
import com.arrl.radiocraft.common.be_networks.network_objects.RadioNetworkObject;
import com.arrl.radiocraft.common.blockentities.radio.RadioBlockEntity;
import com.arrl.radiocraft.common.init.RadiocraftAntennaTypes;
import com.arrl.radiocraft.common.radio.Band;
import com.arrl.radiocraft.common.radio.antenna.AntennaVoicePacket;
import com.arrl.radiocraft.common.radio.antenna.StaticAntenna;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/**
 * Voice arrives on Simple Voice Chat's thread, not the server's (2026-11-21): there an antenna hands it to the radios
 * found on the server thread instead of looking them up (which waited on the server thread for every radio and every
 * frame). A radio on a J-pole's coax hears a frame delivered from another thread, and the antenna knows its network
 * object without a lookup.
 */
@GameTestHolder(Radiocraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class VoiceThreadGameTests {

    private static final BlockPos RADIO = new BlockPos(3, 2, 2);

    @GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 200)
    public static void aRadioHearsVoiceFromTheVoiceThread(GameTestHelper helper) {
        GameTestUtil.radioWithJPole(helper, RADIO); // Coax at RADIO.south(), the J-pole at RADIO.south(2).
        Throwable[] failed = new Throwable[1];
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    if(!GameTestUtil.networkObject(helper, RADIO, RadioNetworkObject.class).isPowered)
                        GameTestUtil.blockEntity(helper, RADIO, RadioBlockEntity.class).toggle();
                })
                .thenWaitUntil(() -> helper.assertTrue(GameTestUtil.networkObject(helper, RADIO.south(2), AntennaNetworkObject.class).getRadios().size() == 1,
                        "The radio is not on the J-pole's coax yet"))
                .thenIdle(2) // The antenna finds its radios on the server thread the tick after they join.
                .thenExecute(() -> {
                    AntennaNetworkObject antenna = GameTestUtil.networkObject(helper, RADIO.south(2), AntennaNetworkObject.class);
                    StaticAntenna<?> onAir = antenna.getAntenna();
                    helper.assertTrue(onAir != null && onAir.getNetworkObj() == antenna, "The J-pole does not know its network object");
                    RadioBlockEntity radio = GameTestUtil.blockEntity(helper, RADIO, RadioBlockEntity.class);
                    ServerLevel level = helper.getLevel();
                    float hz = radio.getFrequency();
                    StaticAntenna<?> sender = new StaticAntenna<>(RadiocraftAntennaTypes.J_POLE, helper.absolutePos(RADIO).east(20), level);
                    AntennaVoicePacket packet = new AntennaVoicePacket(() -> level, new short[960], Band.getBand(hz), hz, 0.5D, sender, UUID.randomUUID());
                    Thread voice = new Thread(() -> {
                        try {
                            antenna.receiveAudioPacket(packet);
                        }
                        catch(Throwable t) {
                            failed[0] = t;
                        }
                    }, "RadioCraft GameTest voice");
                    voice.start();
                    try {
                        voice.join(5000L); // The server thread waits here: a lookup off-thread that waited on it would never finish.
                    }
                    catch(InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    if(voice.isAlive()) {
                        StringBuilder where = new StringBuilder();
                        for(StackTraceElement e : voice.getStackTrace())
                            where.append(System.lineSeparator()).append("  at ").append(e);
                        Radiocraft.LOGGER.error("Voice thread stuck:{}", where);
                    }
                    helper.assertFalse(voice.isAlive(), "Delivering voice off the server thread waited on the server thread");
                    helper.assertTrue(failed[0] == null, "Delivering voice off the server thread threw " + failed[0]);
                    helper.assertTrue(radio.getCarrierGameTime() == level.getGameTime(), "The radio did not hear voice delivered off the server thread");
                })
                .thenSucceed();
    }
}
