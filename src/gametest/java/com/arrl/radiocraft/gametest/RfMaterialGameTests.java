package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.common.radio.Band;
import com.arrl.radiocraft.common.radio.terrain.Clutter;
import com.arrl.radiocraft.common.radio.terrain.MaterialMath;
import com.arrl.radiocraft.common.radio.terrain.RfMaterial;
import com.arrl.radiocraft.common.radio.terrain.TerrainPropagation;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Locale;

/**
 * RF through blocks by what they are made of (2026-11-20; maintainer: planks, glass and stairs are fine, metal, logs and
 * rock are not): the classes blocks fall in, a straight line's loss through walls, and a station boxed in or with a
 * doorway.
 */
@GameTestHolder(Radiocraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class RfMaterialGameTests {

	private static final String BATCH = "rf_materials";
	private static final double TWO_METRES = 146.0e6D, FORTY_METRES = 7.1e6D;

	private static void assertClass(GameTestHelper helper, Block block, RfMaterial expected) {
		RfMaterial got = RfMaterial.of(block.defaultBlockState()).material();
		helper.assertTrue(got == expected, block + " is " + got + ", not " + expected);
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 20, batch = BATCH)
	public static void blocksFallInTheirClasses(GameTestHelper helper) {
		for(Block clear : List.of(Blocks.AIR, Blocks.OAK_PLANKS, Blocks.SPRUCE_STAIRS, Blocks.BIRCH_SLAB, Blocks.GLASS, Blocks.GLASS_PANE,
				Blocks.WHITE_WOOL, Blocks.OAK_LEAVES, Blocks.OAK_DOOR, Blocks.CRAFTING_TABLE, Blocks.TORCH, Blocks.SHORT_GRASS, Blocks.ICE))
			assertClass(helper, clear, RfMaterial.CLEAR);
		for(Block wood : List.of(Blocks.OAK_LOG, Blocks.STRIPPED_SPRUCE_LOG, Blocks.CRIMSON_STEM))
			assertClass(helper, wood, RfMaterial.WOOD);
		for(Block earth : List.of(Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.GRAVEL, Blocks.SNOW_BLOCK, Blocks.CLAY))
			assertClass(helper, earth, RfMaterial.EARTH);
		for(Block rock : List.of(Blocks.STONE, Blocks.DEEPSLATE, Blocks.STONE_BRICKS, Blocks.WHITE_CONCRETE, Blocks.TERRACOTTA,
				Blocks.NETHERRACK, Blocks.OBSIDIAN, Blocks.COBBLESTONE_STAIRS, Blocks.BRICKS))
			assertClass(helper, rock, RfMaterial.ROCK);
		for(Block metal : List.of(Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK, Blocks.COPPER_BLOCK, Blocks.NETHERITE_BLOCK, Blocks.IRON_BARS,
				Blocks.IRON_DOOR, Blocks.ANVIL))
			assertClass(helper, metal, RfMaterial.METAL);
		assertClass(helper, Blocks.WATER, RfMaterial.WATER);
		assertClass(helper, Blocks.BARRIER, RfMaterial.CLEAR);
		float slab = RfMaterial.of(Blocks.STONE_SLAB.defaultBlockState()).fill(), bars = RfMaterial.of(Blocks.IRON_BARS.defaultBlockState()).fill();
		helper.assertTrue(Math.abs(slab - 0.5F) < 1.0E-4F && bars == 0.25F, "A stone slab fills " + slab + ", iron bars " + bars);
		helper.succeed();
	}

	/** The loss on a straight line 1 block above the plot's floor, from x 1 to x 13, with {@code wall} at x 6 to 8. */
	private static double through(GameTestHelper helper, Block wall, double hz) {
		for(int x = 6; x <= 8; x++)
			for(int y = 1; y <= 3; y++)
				for(int z = 5; z <= 9; z++)
					helper.setBlock(new BlockPos(x, y, z), wall);
		Vec3 from = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 7))), to = Vec3.atCenterOf(helper.absolutePos(new BlockPos(13, 2, 7)));
		return Clutter.lineDb(helper.getLevel(), from, to, hz, null);
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 20, batch = BATCH)
	public static void wallsCostWhatTheyAreMadeOf(GameTestHelper helper) {
		double rock = RadiocraftServerConfig.RF_ROCK_DB.get(), metal = RadiocraftServerConfig.RF_METAL_DB.get();
		double planks = through(helper, Blocks.OAK_PLANKS, TWO_METRES), glass = through(helper, Blocks.GLASS, TWO_METRES);
		double logs = through(helper, Blocks.OAK_LOG, TWO_METRES);
		double stone = through(helper, Blocks.STONE, TWO_METRES), stone40 = through(helper, Blocks.STONE, FORTY_METRES);
		double iron40 = through(helper, Blocks.IRON_BLOCK, FORTY_METRES);
		String all = String.format(Locale.ROOT, "planks %.2f, glass %.2f, logs %.2f, stone %.2f (40m %.2f), iron on 40m %.2f dB",
				planks, glass, logs, stone, stone40, iron40);
		helper.assertTrue(planks == 0.0D && glass == 0.0D, "Planks and glass cost something: " + all);
		helper.assertTrue(Math.abs(stone - 3 * rock) < 1.0E-6D, "Three blocks of stone on 2m: " + all);
		helper.assertTrue(logs > 0.0D && logs < stone, "Logs should cost less than stone: " + all);
		helper.assertTrue(Math.abs(stone40 - 3 * rock * MaterialMath.bandScale(FORTY_METRES)) < 1.0E-6D, "40m through stone should lose less: " + all);
		helper.assertTrue(iron40 >= Math.min(RadiocraftServerConfig.TERRAIN_MATERIAL_MAX_DB.get(), 3 * metal) - 1.0E-6D, "Metal should stop 40m too: " + all);
		helper.succeed();
	}

	/** An iron box round a station at the plot's middle, with a doorway east if {@code door}; returns its 2m loss to the east. */
	private static double boxed(GameTestHelper helper, boolean door) {
		BlockPos centre = new BlockPos(7, 3, 7);
		for(int x = -2; x <= 2; x++)
			for(int y = -2; y <= 3; y++)
				for(int z = -2; z <= 2; z++) {
					boolean shell = Math.abs(x) == 2 || Math.abs(z) == 2 || y == -2 || y == 3;
					helper.setBlock(centre.offset(x, y, z), shell ? Blocks.IRON_BLOCK : Blocks.AIR);
				}
		if(door)
			for(int y = -1; y <= 2; y++)
				for(int z = -1; z <= 1; z++)
					helper.setBlock(centre.offset(2, y, z), Blocks.AIR);
		BlockPos at = helper.absolutePos(centre).below(); // The station's block: its antenna is 1.5 above it.
		return Clutter.endDb(helper.getLevel(), at, at.east(200), Double.NaN, TWO_METRES);
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 20, batch = BATCH)
	public static void aDoorwayLetsTheSignalOut(GameTestHelper helper) {
		long count = Clutter.PROFILES_WORKED_OUT.sum(), nanos = Clutter.PROFILE_NANOS.sum();
		double sealed = boxed(helper, false), open = boxed(helper, true);
		for(int i = 0; i < 50; i++)
			boxed(helper, true);
		Radiocraft.LOGGER.info(String.format(Locale.ROOT, "[rf materials] one station's ray profile: %.1f us",
				(Clutter.PROFILE_NANOS.sum() - nanos) / 1000.0D / Math.max(1L, Clutter.PROFILES_WORKED_OUT.sum() - count)));
		// Neighbouring test plots may lie further east: the doorway need only take off the iron.
		helper.assertTrue(sealed >= 25.0D && open <= sealed - 20.0D, String.format(Locale.ROOT, "Sealed in iron %.1f dB, with a doorway towards the far station %.1f dB", sealed, open));
		helper.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 20, batch = BATCH)
	public static void theNetherHasNoFlatFade(GameTestHelper helper) {
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		helper.assertTrue(nether != null, "No Nether");
		boolean was = RadiocraftServerConfig.TERRAIN_ENABLED.get();
		RadiocraftServerConfig.TERRAIN_ENABLED.set(true);
		try {
			BlockPos a = new BlockPos(0, 64, 0);
			double far = TerrainPropagation.factor(nether, Band.getBand(146_520_000.0F), a, false, a.east(100), false, false);
			helper.assertTrue(far == 1.0D, "Open Nether air should not fade 2m by distance: " + far);
			helper.assertTrue(Clutter.range(nether) == RadiocraftServerConfig.TERRAIN_MATERIAL_RANGE_CEILING.get(), "The Nether's rays look " + Clutter.range(nether));
		}
		finally {
			RadiocraftServerConfig.TERRAIN_ENABLED.set(was);
		}
		helper.succeed();
	}
}
