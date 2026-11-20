package com.arrl.radiocraft.common.radio.terrain;

import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.common.init.RadiocraftTags;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What a block is made of, as far as RF is concerned (2026-11-20; maintainer: planks, glass and stairs are fine, metal,
 * logs and rock are not). Each class costs a loss per block on 2m, set in the server config; HF loses less
 * ({@link MaterialMath#bandScale}), except through metal, which stops every band.
 * <p>
 * A block's class comes from the radiocraft:rf_* tags if it is in one, else from vanilla's log and leaf tags, else
 * from its sound: every mod gives its blocks a sound, so a modded machine that clanks counts as metal and a modded
 * stone as rock. A block that is not a full cube (a slab, a wall, iron bars) costs its share of the cube. Worked out
 * once per block state and kept.
 */
public enum RfMaterial {
	CLEAR, WOOD, EARTH, ROCK, WATER, METAL;

	/** The class of a block and how much of its cube it fills, 0 to 1. */
	public record Of(RfMaterial material, float fill) {
		static final Of NONE = new Of(CLEAR, 0.0F);

		/** Loss in dB through a whole block of this on 2m, or (metal) on every band. */
		public double db() {
			return fill * material.db();
		}
	}

	private static final Map<BlockState, Of> KNOWN = new ConcurrentHashMap<>();

	private static final Set<SoundType> METAL_SOUNDS = Set.of(SoundType.METAL, SoundType.COPPER, SoundType.COPPER_BULB,
			SoundType.COPPER_GRATE, SoundType.NETHERITE_BLOCK, SoundType.ANVIL, SoundType.CHAIN, SoundType.LANTERN,
			SoundType.HEAVY_CORE, SoundType.VAULT, SoundType.TRIAL_SPAWNER);
	private static final Set<SoundType> EARTH_SOUNDS = Set.of(SoundType.GRAVEL, SoundType.SAND, SoundType.SUSPICIOUS_SAND,
			SoundType.SUSPICIOUS_GRAVEL, SoundType.ROOTED_DIRT, SoundType.MUD, SoundType.SOUL_SAND, SoundType.SOUL_SOIL,
			SoundType.SNOW, SoundType.POWDER_SNOW, SoundType.GRASS, SoundType.MOSS, SoundType.NYLIUM,
			SoundType.MUDDY_MANGROVE_ROOTS, SoundType.WART_BLOCK);
	private static final Set<SoundType> CLEAR_SOUNDS = Set.of(SoundType.WOOD, SoundType.NETHER_WOOD, SoundType.BAMBOO_WOOD,
			SoundType.CHERRY_WOOD, SoundType.WOOL, SoundType.GLASS, SoundType.SCAFFOLDING, SoundType.LADDER, SoundType.BAMBOO,
			SoundType.SLIME_BLOCK, SoundType.HONEY_BLOCK, SoundType.AZALEA_LEAVES, SoundType.CHERRY_LEAVES, SoundType.CANDLE,
			SoundType.AZALEA, SoundType.FLOWERING_AZALEA, SoundType.SPONGE, SoundType.WET_SPONGE);

	/** Loss in dB per whole block of this class on 2m (metal: on every band), from the server config. */
	public double db() {
		return switch(this) {
			case CLEAR -> 0.0D;
			case WOOD -> RadiocraftServerConfig.RF_WOOD_DB.get();
			case EARTH -> RadiocraftServerConfig.RF_EARTH_DB.get();
			case ROCK -> RadiocraftServerConfig.RF_ROCK_DB.get();
			case WATER -> RadiocraftServerConfig.RF_WATER_DB.get();
			case METAL -> RadiocraftServerConfig.RF_METAL_DB.get();
		};
	}

	/** The class of {@code state} and how much of its block it fills. Safe on any thread (tags are read, never the level). */
	public static Of of(BlockState state) {
		Of known = KNOWN.get(state);
		if(known == null) {
			known = classify(state);
			KNOWN.put(state, known);
		}
		return known;
	}

	/** Forgets every block's class: tags were reloaded. */
	public static void forget() {
		KNOWN.clear();
	}

	private static Of classify(BlockState state) {
		if(state.isAir() || state.is(RadiocraftTags.Blocks.RF_TRANSPARENT) || state.is(BlockTags.LEAVES)
				|| state.is(RadiocraftTags.Blocks.ANTENNA_BLOCKS) || state.is(RadiocraftTags.Blocks.COAX_BLOCKS)
				|| state.is(Blocks.BARRIER) || state.is(Blocks.STRUCTURE_VOID) || state.is(Blocks.LIGHT))
			return Of.NONE; // A station's own antenna, mast and coax never shade it; nor do the invisible technical blocks.
		VoxelShape shape = state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
		if(shape.isEmpty()) { // Plants, torches, rails, fluids.
			if(state.getFluidState().is(FluidTags.WATER))
				return new Of(WATER, 1.0F);
			if(state.getFluidState().is(FluidTags.LAVA))
				return new Of(EARTH, 1.0F);
			return Of.NONE;
		}
		float fill = fill(shape);
		RfMaterial material = material(state);
		return material == CLEAR ? Of.NONE : new Of(material, fill);
	}

	private static RfMaterial material(BlockState state) {
		if(state.is(RadiocraftTags.Blocks.RF_METAL))
			return METAL;
		if(state.is(RadiocraftTags.Blocks.RF_ROCK))
			return ROCK;
		if(state.is(RadiocraftTags.Blocks.RF_EARTH))
			return EARTH;
		if(state.is(RadiocraftTags.Blocks.RF_WOOD) || state.is(BlockTags.LOGS))
			return WOOD;
		if(state.is(Blocks.ICE) || state.is(BlockTags.ICE))
			return CLEAR; // Glassy: its sound is glass already, but packed and blue ice are stone.
		@SuppressWarnings("deprecation")
		SoundType sound = state.getSoundType();
		if(METAL_SOUNDS.contains(sound))
			return METAL;
		if(EARTH_SOUNDS.contains(sound))
			return EARTH;
		if(CLEAR_SOUNDS.contains(sound))
			return CLEAR;
		return ROCK; // Stone, deepslate, bricks, concrete, terracotta, netherrack, and whatever else is solid.
	}

	/** How much of its block a collision shape fills: a slab half, a stair three quarters, never under a quarter. */
	static float fill(VoxelShape shape) {
		double volume = 0.0D;
		for(AABB box : shape.toAabbs())
			volume += box.getXsize() * box.getYsize() * box.getZsize();
		return (float)Math.max(0.25D, Math.min(1.0D, volume));
	}

	/**
	 * True for natural ground, which the terrain map counts as hills: stone, dirt, sand, gravel, terracotta, snow, ice,
	 * ores, netherrack, end stone, and water's surface. Trees and anything built are left to the rays from each station.
	 */
	public static boolean isNaturalGround(BlockState state) {
		if(!state.getFluidState().isEmpty())
			return state.getFluidState().is(FluidTags.WATER);
		return state.is(RadiocraftTags.Blocks.RF_TERRAIN) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER)
				|| state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.TERRACOTTA) || state.is(BlockTags.SNOW)
				|| state.is(BlockTags.ICE) || state.is(BlockTags.NYLIUM) || state.is(net.neoforged.neoforge.common.Tags.Blocks.ORES)
				|| state.is(net.neoforged.neoforge.common.Tags.Blocks.GRAVELS) || state.is(net.neoforged.neoforge.common.Tags.Blocks.SANDSTONE_BLOCKS)
				|| state.is(Blocks.CLAY) || state.is(Blocks.BEDROCK) || state.is(Blocks.CALCITE) || state.is(Blocks.DRIPSTONE_BLOCK)
				|| state.is(Blocks.END_STONE) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.SOUL_SOIL) || state.is(Blocks.SOUL_SAND)
				|| state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE) || state.is(Blocks.SMOOTH_BASALT)
				|| state.is(Blocks.AMETHYST_BLOCK) || state.is(Blocks.BUDDING_AMETHYST);
	}
}
