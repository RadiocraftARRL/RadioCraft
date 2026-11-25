package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.blockentities.MicrowaveRadioBlockEntity;
import com.arrl.radiocraft.common.blockentities.TeletypeBlockEntity;
import com.arrl.radiocraft.common.blockentities.TelephoneBlockEntity;
import com.arrl.radiocraft.common.blockentities.radio.RadioBlockEntity;
import com.arrl.radiocraft.common.blocks.WireBundleBlock;
import com.arrl.radiocraft.common.blocks.WireBlock;
import com.arrl.radiocraft.common.init.RadiocraftBlocks;
import com.arrl.radiocraft.common.radio.BEVoiceReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Data wire (maintainer, 2026-10-30): it links radios to accessories, wired speakers and microwave stations that do not
 * touch, and power wire no longer does.
 */
@GameTestHolder(Radiocraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class DataWireGameTests {

	/** A wall speaker on a run of power wire from the radio is not played any more. */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 100)
	public static void powerWireNoLongerReachesSpeakers(GameTestHelper helper) {
		BlockPos radio = new BlockPos(2, 1, 2);
		helper.setBlock(radio, RadiocraftBlocks.HF_RADIO_20M.get());
		helper.setBlock(radio.east(3), RadiocraftBlocks.WALL_SPEAKER.get());
		helper.startSequence()
				.thenIdle(2)
				.thenExecute(() -> {
					GameTestUtil.placeWire(helper, radio.east(), RadiocraftBlocks.WIRE.get());
					GameTestUtil.placeWire(helper, radio.east(2), RadiocraftBlocks.WIRE.get());
				})
				.thenIdle(45) // Long enough for two speaker refreshes and the walk cache to lapse.
				.thenExecute(() -> {
					List<BEVoiceReceiver.WiredSpeaker> wired = GameTestUtil.blockEntity(helper, radio, RadioBlockEntity.class).getVoiceReceiver().getWiredSpeakers();
					helper.assertTrue(wired.isEmpty(), "Power wire still reached a speaker: " + wired);
				})
				.thenSucceed();
	}

	/** A teletype five blocks from its radio, joined by data wire, works through it. */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 100)
	public static void teletypeReachesItsRadioOverDataWire(GameTestHelper helper) {
		BlockPos radio = new BlockPos(1, 1, 2), teletype = new BlockPos(6, 1, 2);
		helper.setBlock(radio, RadiocraftBlocks.HF_RADIO_20M.get());
		helper.setBlock(teletype, RadiocraftBlocks.TELETYPE.get());
		for(int x = 2; x <= 5; x++)
			GameTestUtil.placeWire(helper, new BlockPos(x, 1, 2), RadiocraftBlocks.DATA_WIRE.get());
		helper.startSequence()
				.thenIdle(2)
				.thenWaitUntil(() -> {
					List<RadioBlockEntity> radios = GameTestUtil.blockEntity(helper, teletype, TeletypeBlockEntity.class).getRadios();
					helper.assertTrue(radios.size() == 1 && radios.getFirst().getBlockPos().equals(helper.absolutePos(radio)),
							"The teletype did not find its radio over data wire: " + radios);
				})
				.thenSucceed();
	}

	/** A telephone wired to a microwave radio with data wire laid in a bundle beside power wire is one of its stations. */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 100)
	public static void microwaveServesAStationOverDataWireInABundle(GameTestHelper helper) {
		BlockPos microwave = new BlockPos(1, 1, 3), phone = new BlockPos(6, 1, 3);
		helper.setBlock(microwave, RadiocraftBlocks.MICROWAVE_RADIO.get());
		helper.setBlock(phone, RadiocraftBlocks.TELEPHONE.get());
		for(int x = 2; x <= 5; x++)
			GameTestUtil.placeWire(helper, new BlockPos(x, 1, 3), RadiocraftBlocks.WIRE.get());
		for(int x = 2; x <= 5; x++) {
			helper.assertTrue(WireBundleBlock.canAdd(helper.getLevel(), helper.absolutePos(new BlockPos(x, 1, 3)), RadiocraftBlocks.DATA_WIRE.get()),
					"Data wire cannot go in with power wire");
			WireBundleBlock.add(helper.getLevel(), helper.absolutePos(new BlockPos(x, 1, 3)), RadiocraftBlocks.DATA_WIRE.get());
		}
		helper.startSequence()
				.thenIdle(2)
				.thenWaitUntil(() -> {
					MicrowaveRadioBlockEntity radio = GameTestUtil.blockEntity(helper, microwave, MicrowaveRadioBlockEntity.class);
					helper.assertTrue(radio.stations().stream().anyMatch(be -> be instanceof TelephoneBlockEntity),
							"The telephone on the data wire is not one of the microwave radio's stations: " + radio.stations());
					helper.assertTrue(MicrowaveRadioBlockEntity.servingStation(helper.getLevel(), helper.absolutePos(phone)).contains(radio),
							"The telephone does not see the microwave radio serving it");
				})
				.thenSucceed();
	}

	/**
	 * Dyed data wire links like plain data wire, and two colours run side by side stay apart: a red run reaches its
	 * teletype; a red run that changes to blue half way does not.
	 */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 100)
	public static void dyedDataWireJoinsOnlyItsOwnColour(GameTestHelper helper) {
		WireBlock red = RadiocraftBlocks.COLOURED_DATA_WIRE.get(net.minecraft.world.item.DyeColor.RED).get();
		WireBlock blue = RadiocraftBlocks.COLOURED_DATA_WIRE.get(net.minecraft.world.item.DyeColor.BLUE).get();
		BlockPos radio = new BlockPos(1, 1, 1), teletype = new BlockPos(6, 1, 1);
		BlockPos radio2 = new BlockPos(1, 1, 4), teletype2 = new BlockPos(6, 1, 4);
		helper.setBlock(radio, RadiocraftBlocks.HF_RADIO_20M.get());
		helper.setBlock(teletype, RadiocraftBlocks.TELETYPE.get());
		helper.setBlock(radio2, RadiocraftBlocks.HF_RADIO_20M.get());
		helper.setBlock(teletype2, RadiocraftBlocks.TELETYPE.get());
		for(int x = 2; x <= 5; x++) {
			GameTestUtil.placeWire(helper, new BlockPos(x, 1, 1), red);
			GameTestUtil.placeWire(helper, new BlockPos(x, 1, 4), x <= 3 ? red : blue);
		}
		helper.startSequence()
				.thenIdle(2)
				.thenWaitUntil(() -> helper.assertTrue(GameTestUtil.blockEntity(helper, teletype, TeletypeBlockEntity.class).getRadios().size() == 1,
						"The teletype did not find its radio over red data wire"))
				.thenExecute(() -> helper.assertTrue(GameTestUtil.blockEntity(helper, teletype2, TeletypeBlockEntity.class).getRadios().isEmpty(),
						"Red data wire joined blue"))
				.thenSucceed();
	}

	/**
	 * A data wire joins only the devices at its ends (maintainer, 2026-11-09): a computer wired to another computer is
	 * not on the bus of the radio interface touching that one, so it does not reach its radios. The other computer,
	 * touching the interface, is.
	 */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 40)
	public static void dataWireDoesNotLinkThroughADevice(GameTestHelper helper) {
		net.minecraft.core.BlockPos host = new net.minecraft.core.BlockPos(2, 1, 2), radioInterface = new net.minecraft.core.BlockPos(3, 1, 2),
				client = new net.minecraft.core.BlockPos(2, 1, 6);
		helper.setBlock(host, com.arrl.radiocraft.common.init.RadiocraftBlocks.RADIO_COMPUTER.get());
		helper.setBlock(radioInterface, com.arrl.radiocraft.common.init.RadiocraftBlocks.RADIO_INTERFACE.get());
		helper.setBlock(client, com.arrl.radiocraft.common.init.RadiocraftBlocks.RADIO_COMPUTER.get());
		for(int z = 3; z <= 5; z++)
			GameTestUtil.placeWire(helper, new net.minecraft.core.BlockPos(2, 1, z), com.arrl.radiocraft.common.init.RadiocraftBlocks.DATA_WIRE.get());
		helper.runAfterDelay(2, () -> {
			com.arrl.radiocraft.common.blockentities.StationBus hostBus = com.arrl.radiocraft.common.blockentities.StationBus.find(helper.getLevel(), helper.absolutePos(host));
			com.arrl.radiocraft.common.blockentities.StationBus clientBus = com.arrl.radiocraft.common.blockentities.StationBus.find(helper.getLevel(), helper.absolutePos(client));
			helper.assertTrue(hostBus.interfaces().size() == 1, "The computer touching the interface should have it on its bus");
			helper.assertTrue(clientBus.interfaces().isEmpty(), "A computer wired to another must not reach the interface touching that one");
			helper.succeed();
		});
	}

	/** A junction box joins data wire of different colours (2026-11-09): red in, blue out, the two computers reach each other. */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 40)
	public static void junctionJoinsDataWireColours(GameTestHelper helper) {
		net.minecraft.core.BlockPos a = new net.minecraft.core.BlockPos(2, 1, 1), junction = new net.minecraft.core.BlockPos(2, 1, 4),
				b = new net.minecraft.core.BlockPos(2, 1, 7);
		helper.setBlock(a, com.arrl.radiocraft.common.init.RadiocraftBlocks.RADIO_COMPUTER.get());
		helper.setBlock(b, com.arrl.radiocraft.common.init.RadiocraftBlocks.RADIO_COMPUTER.get());
		helper.setBlock(junction, com.arrl.radiocraft.common.init.RadiocraftBlocks.WIRE_JUNCTION.get());
		for(int z = 2; z <= 3; z++)
			GameTestUtil.placeWire(helper, new net.minecraft.core.BlockPos(2, 1, z),
					com.arrl.radiocraft.common.init.RadiocraftBlocks.COLOURED_DATA_WIRE.get(net.minecraft.world.item.DyeColor.RED).get());
		for(int z = 5; z <= 6; z++)
			GameTestUtil.placeWire(helper, new net.minecraft.core.BlockPos(2, 1, z),
					com.arrl.radiocraft.common.init.RadiocraftBlocks.COLOURED_DATA_WIRE.get(net.minecraft.world.item.DyeColor.BLUE).get());
		helper.runAfterDelay(2, () -> {
			java.util.List<net.minecraft.core.BlockPos> reached = com.arrl.radiocraft.common.be_networks.DataWire.reached(helper.getLevel(), helper.absolutePos(a));
			helper.assertTrue(reached.contains(helper.absolutePos(b)), "Red and blue data wire did not join through the junction box: " + reached);
			helper.assertFalse(reached.contains(helper.absolutePos(junction)), "The junction box is a meeting point, not a device");
			helper.succeed();
		});
	}

    /** 2026-11-25 playtest: a data wire into the computer's side stopped a pixel short of its cabinet. */
    @GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 20)
    public static void dataWireReachesTheComputerCabinet(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 2), RadiocraftBlocks.RADIO_COMPUTER.get());
        BlockPos wirePos = new BlockPos(1, 1, 2);
        GameTestUtil.placeWire(helper, wirePos, RadiocraftBlocks.DATA_WIRE.get());
        net.minecraft.world.level.block.state.BlockState state = helper.getBlockState(wirePos);
        WireBlock wire = (WireBlock)state.getBlock();
        int reach = wire.look(helper.getLevel(), helper.absolutePos(wirePos), state).stubReach(net.minecraft.core.Direction.EAST);
        helper.assertTrue(reach == 1, "The stub reaches " + reach + " px into the computer's block, not 1");
        helper.succeed();
    }
}
