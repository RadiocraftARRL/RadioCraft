package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.api.antenna.IAntenna;
import com.arrl.radiocraft.api.capabilities.IVHFHandheldCapability;
import com.arrl.radiocraft.common.be_networks.network_objects.AntennaNetworkObject;
import com.arrl.radiocraft.common.be_networks.network_objects.RadioNetworkObject;
import com.arrl.radiocraft.common.blockentities.DeskChargerBlockEntity;
import com.arrl.radiocraft.common.blockentities.radio.RadioBlockEntity;
import com.arrl.radiocraft.common.blocks.antennas.DoubleVHFAntennaBlock;
import com.arrl.radiocraft.common.blocks.WireBundleBlock;
import com.arrl.radiocraft.common.capabilities.RadiocraftCapabilities;
import com.arrl.radiocraft.common.init.RadiocraftBlocks;
import com.arrl.radiocraft.common.init.RadiocraftItems;
import com.arrl.radiocraft.common.radio.Band;
import com.arrl.radiocraft.common.radio.feeder.LeakyFeederIndex;
import com.arrl.radiocraft.common.radio.feeder.LeakyFeeders;
import com.arrl.radiocraft.common.radio.terrain.TerrainPropagation;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Radiating coax, the leaky feeder (2026-11-20): which handhelds couple to it, what its coax serves, and how strong the
 * paths along it are. Voice itself needs a player; these check the strengths the voice paths use
 * ({@link LeakyFeeders#toward}, {@link LeakyFeeders#from}, {@link LeakyFeeders#between}).
 */
@GameTestHolder(Radiocraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class LeakyFeederGameTests {

	private static final String BATCH = "leaky_feeder";
	private static final BlockPos HEAD = new BlockPos(1, 2, 1);
	/** Chargers: 3 blocks off the far end of the cable, 3 off its near end, and 12 off it (out of range). */
	private static final BlockPos NEAR_FAR_END = new BlockPos(4, 2, 12), NEAR_HEAD = new BlockPos(4, 2, 4), AWAY = new BlockPos(13, 2, 6);

	/** Radiating coax south from the head along x = 1, from z = 2 to 14. */
	private static void layFeeder(GameTestHelper helper) {
		for(int z = 2; z <= 14; z++)
			GameTestUtil.placeWire(helper, new BlockPos(HEAD.getX(), HEAD.getY(), z), RadiocraftBlocks.RADIATING_COAX.get());
	}

	private static void dock(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, RadiocraftBlocks.DESK_CHARGER.get());
		ItemStack stack = new ItemStack(RadiocraftItems.VHF_HANDHELD.get());
		IVHFHandheldCapability cap = stack.getCapability(RadiocraftCapabilities.VHF_HANDHELDS);
		cap.setPowered(true);
		IEnergyStorage battery = stack.getCapability(Capabilities.EnergyStorage.ITEM);
		battery.receiveEnergy(battery.getMaxEnergyStored(), false);
		GameTestUtil.blockEntity(helper, pos, DeskChargerBlockEntity.class).inventory.setStackInSlot(0, stack);
	}

	private static IAntenna docked(GameTestHelper helper, BlockPos pos) {
		return GameTestUtil.blockEntity(helper, pos, DeskChargerBlockEntity.class).dockedHandheld();
	}

	private static void update(GameTestHelper helper) {
		LeakyFeeders.update(helper.getLevel().getServer().getAllLevels(), helper.getLevel().getServer().getTickCount());
	}

	private static Band twoMetres() {
		return Band.getBand(146_520_000.0F);
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void handheldsCoupleOnlyNearTheCable(GameTestHelper helper) {
		layFeeder(helper);
		dock(helper, NEAR_FAR_END);
		dock(helper, AWAY);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(docked(helper, NEAR_FAR_END) != null && docked(helper, AWAY) != null, "The handhelds are not on the air yet"))
				.thenExecute(() -> {
					helper.assertTrue(LeakyFeederIndex.of(helper.getLevel()).contains(helper.absolutePos(new BlockPos(1, 2, 8))), "The cable is not in the index");
					update(helper);
					LeakyFeeders.Coupled near = LeakyFeeders.snapshot().coupled().get(docked(helper, NEAR_FAR_END));
					helper.assertTrue(near != null && near.coupling() > 0.5D, "A handheld 3 blocks off the cable should couple fully, got " + near);
					helper.assertTrue(near.run().length() == 13, "The run should be the 13 blocks laid, was " + near.run().length());
					helper.assertTrue(LeakyFeeders.snapshot().coupled().get(docked(helper, AWAY)) == null, "A handheld 12 blocks off the cable should not couple");
				})
				.thenSucceed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 200, batch = BATCH)
	public static void radioOnTheFeederReachesHandheldsAlongIt(GameTestHelper helper) {
		helper.setBlock(HEAD, RadiocraftBlocks.VHF_BASE_STATION.get());
		layFeeder(helper);
		dock(helper, NEAR_FAR_END);
		dock(helper, NEAR_HEAD);
		RadioBlockEntity radio = GameTestUtil.blockEntity(helper, HEAD, RadioBlockEntity.class);
		helper.startSequence()
				.thenExecute(() -> {
					if(!GameTestUtil.networkObject(helper, HEAD, RadioNetworkObject.class).isPowered)
						radio.toggle();
				})
				.thenWaitUntil(() -> helper.assertTrue(radio.getBareConnector() != null && docked(helper, NEAR_FAR_END) != null && docked(helper, NEAR_HEAD) != null,
						"The radio (on its feeder, no antenna) and the handhelds are not on the air yet"))
				.thenExecute(() -> {
					update(helper);
					IAntenna bare = radio.getBareConnector();
					IAntenna far = docked(helper, NEAR_FAR_END), near = docked(helper, NEAR_HEAD);
					LeakyFeeders.Coupled coupled = LeakyFeeders.snapshot().coupled().get(far);
					helper.assertTrue(coupled != null && !coupled.run().isPassive() && coupled.run().endpoints().containsKey(bare),
							"The feeder's run should serve the radio's bare connector: " + (coupled == null ? null : coupled.run().endpoints()));
					Band band = twoMetres();
					double down = LeakyFeeders.toward(bare, far, band, 146_520_000.0F, 1.0D, 0.0D);
					double up = LeakyFeeders.from(far, bare, band, 146_520_000.0F, 0.0D);
					helper.assertTrue(down > 0.5D && up > 0.5D, "12 blocks down the feeder should be strong both ways, was " + down + " and " + up);
					helper.assertTrue(LeakyFeeders.toward(bare, far, Band.getBand(14_200_000.0F), 14_200_000.0F, 1.0D, 0.0D) == 0.0D, "The feeder does not radiate on HF");
					double across = LeakyFeeders.between(near, far, band, 146_520_000.0F, 0.0D);
					helper.assertTrue(across > 0.3D, "Two handhelds on one run should hear each other along it, was " + across);
					helper.assertTrue(LeakyFeeders.toward(bare, far, band, 146_520_000.0F, 1.0D, 0.9D) == 0.9D, "A stronger path of its own stays as it is");
				})
				.thenSucceed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 300, batch = BATCH)
	public static void antennaWithoutRadioIsPassive(GameTestHelper helper) {
		helper.setBlock(HEAD, RadiocraftBlocks.J_POLE_ANTENNA.get().defaultBlockState().setValue(DoubleVHFAntennaBlock.HALF, DoubleBlockHalf.LOWER));
		helper.setBlock(HEAD.above(), RadiocraftBlocks.J_POLE_ANTENNA.get().defaultBlockState().setValue(DoubleVHFAntennaBlock.HALF, DoubleBlockHalf.UPPER));
		layFeeder(helper);
		dock(helper, NEAR_FAR_END);
		helper.startSequence()
				.thenWaitUntil(() -> {
					AntennaNetworkObject antenna = GameTestUtil.networkObject(helper, HEAD, AntennaNetworkObject.class);
					helper.assertTrue(antenna.getAntenna() != null && docked(helper, NEAR_FAR_END) != null, "The J-pole or the handheld is not up yet");
				})
				.thenExecute(() -> {
					update(helper);
					IAntenna jpole = GameTestUtil.networkObject(helper, HEAD, AntennaNetworkObject.class).getAntenna();
					LeakyFeeders.Coupled coupled = LeakyFeeders.snapshot().coupled().get(docked(helper, NEAR_FAR_END));
					helper.assertTrue(coupled != null && coupled.run().isPassive() && coupled.run().endpoints().containsKey(jpole),
							"With no radio the run should be passive, through the J-pole: " + (coupled == null ? null : coupled.run().endpoints()));
					helper.assertTrue(LeakyFeeders.toward(jpole, docked(helper, NEAR_FAR_END), twoMetres(), 146_520_000.0F, 1.0D, 0.0D) == 0.0D,
							"A passive feeder only relays: the antenna sends nothing down it of its own");
				})
				.thenSucceed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void breakingTheCableSplitsTheRun(GameTestHelper helper) {
		layFeeder(helper);
		dock(helper, NEAR_FAR_END);
		dock(helper, NEAR_HEAD);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(docked(helper, NEAR_FAR_END) != null && docked(helper, NEAR_HEAD) != null, "The handhelds are not on the air yet"))
				.thenExecute(() -> {
					update(helper);
					helper.assertTrue(LeakyFeeders.between(docked(helper, NEAR_HEAD), docked(helper, NEAR_FAR_END), twoMetres(), 146_520_000.0F, 0.0D) > 0.0D, "Whole, the run joins them");
					helper.setBlock(new BlockPos(1, 2, 8), Blocks.AIR);
					update(helper);
					helper.assertTrue(LeakyFeeders.between(docked(helper, NEAR_HEAD), docked(helper, NEAR_FAR_END), twoMetres(), 146_520_000.0F, 0.0D) == 0.0D,
							"Cut in the middle, the two halves are separate runs");
				})
				.thenSucceed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 40, batch = BATCH)
	public static void radiatingCoaxStaysOutOfBundles(GameTestHelper helper) {
		GameTestUtil.placeWire(helper, HEAD, RadiocraftBlocks.RADIATING_COAX.get());
		GameTestUtil.placeWire(helper, HEAD.east(2), RadiocraftBlocks.WIRE.get());
		helper.assertFalse(WireBundleBlock.canAdd(helper.getLevel(), helper.absolutePos(HEAD), RadiocraftBlocks.WIRE.get()), "Wire laid into radiating coax");
		helper.assertFalse(WireBundleBlock.canAdd(helper.getLevel(), helper.absolutePos(HEAD.east(2)), RadiocraftBlocks.RADIATING_COAX.get()), "Radiating coax laid into wire");
		helper.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 20, batch = BATCH)
	public static void netherLineOfSightIsShortOnVhf(GameTestHelper helper) {
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		helper.assertTrue(nether != null, "No Nether");
		BlockPos a = new BlockPos(0, 64, 0);
		double near = TerrainPropagation.factor(nether, twoMetres(), a, true, a.east(32), true, false);
		double far = TerrainPropagation.factor(nether, twoMetres(), a, true, a.east(100), true, false);
		double hf = TerrainPropagation.factor(nether, Band.getBand(14_200_000.0F), a, true, a.east(100), true, false);
		helper.assertTrue(Math.abs(near - 0.5D) < 1.0E-6D && far == 0.0D && hf == 1.0D,
				"Nether VHF should fade to nothing at 64 blocks and leave HF alone: " + near + ", " + far + ", " + hf);
		helper.succeed();
	}
}
