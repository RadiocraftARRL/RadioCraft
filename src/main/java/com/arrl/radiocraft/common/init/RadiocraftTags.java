package com.arrl.radiocraft.common.init;

import com.arrl.radiocraft.Radiocraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public class RadiocraftTags {

	public static class Blocks {

		public static final TagKey<Block> ANTENNA_BLOCKS = TagKey.create(Registries.BLOCK, Radiocraft.id("antenna_blocks"));
		public static final TagKey<Block> ANTENNA_WIRE_HOLDERS = TagKey.create(Registries.BLOCK, Radiocraft.id("antenna_wire_holders"));
		public static final TagKey<Block> COAX_BLOCKS = TagKey.create(Registries.BLOCK, Radiocraft.id("coax_blocks"));
		public static final TagKey<Block> POWER_BLOCKS = TagKey.create(Registries.BLOCK, Radiocraft.id("power_blocks"));
		/** Blocks data wire runs into (radios always do, see {@code WireBlock#isDataConnection}). */
		public static final TagKey<Block> DATA_BLOCKS = TagKey.create(Registries.BLOCK, Radiocraft.id("data_blocks"));
		/**
		 * Redstone signal sources whose output is a reading, not a switch (weather instruments, the WEFAX receiver's
		 * alarm): their updates make no redstone interference.
		 */
		public static final TagKey<Block> QUIET_SIGNAL_SOURCES = TagKey.create(Registries.BLOCK, Radiocraft.id("quiet_signal_sources"));
		/**
		 * Outdoor warning sirens a commercial radio can speak through when its data wire reaches them (2026-11-13): the
		 * electronic sirens of Another Weather Mod. Any segment of one counts; the voice comes out of its top.
		 */
		public static final TagKey<Block> SIREN_SPEAKERS = TagKey.create(Registries.BLOCK, Radiocraft.id("siren_speakers"));
		/** Blocks RF passes through: an antenna or a handheld under a roof of these is as good as outside. */
		public static final TagKey<Block> RF_TRANSPARENT = TagKey.create(Registries.BLOCK, Radiocraft.id("rf_transparent"));
		/**
		 * Blocks moved into an RF material class (2026-11-20, {@code RfMaterial}): for datapacks and other mods' blocks,
		 * ahead of the class a block's sound gives it. Empty by default.
		 */
		public static final TagKey<Block> RF_WOOD = TagKey.create(Registries.BLOCK, Radiocraft.id("rf_wood"));
		public static final TagKey<Block> RF_EARTH = TagKey.create(Registries.BLOCK, Radiocraft.id("rf_earth"));
		public static final TagKey<Block> RF_ROCK = TagKey.create(Registries.BLOCK, Radiocraft.id("rf_rock"));
		public static final TagKey<Block> RF_METAL = TagKey.create(Registries.BLOCK, Radiocraft.id("rf_metal"));
		/** Extra blocks the terrain map counts as natural ground (hills), beside the vanilla stone, dirt and sand tags. */
		public static final TagKey<Block> RF_TERRAIN = TagKey.create(Registries.BLOCK, Radiocraft.id("rf_terrain"));
	}

}
