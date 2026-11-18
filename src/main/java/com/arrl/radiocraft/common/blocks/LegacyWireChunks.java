package com.arrl.radiocraft.common.blocks;

import com.arrl.radiocraft.Radiocraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Chunks saved before 1.14 hold dyed wire as blocks of their own (each colour with every wire property,
 * {@code radiocraft:coax_wire_red[north=true,hug=east,...]}). Since 1.14 a dyed block has no properties
 * ({@link DyedWireBlock}), so reading those would drop how each wire was laid. Before the chunk is read
 * ({@code mixin.MixinChunkSerializerWireColour}) each such palette entry is renamed to the plain wire with the same
 * properties, and every position using it gets a colour block entity: the world looks and joins up as it did, and the
 * network rules see the same colours.
 */
public final class LegacyWireChunks {

	private LegacyWireChunks() {}

	private record Legacy(String plain, DyeColor colour) {}

	@Nullable
	private static volatile Map<String, Legacy> legacy;

	private static Map<String, Legacy> legacy() {
		Map<String, Legacy> map = legacy;
		if(map == null) {
			map = new HashMap<>();
			for(Block block : BuiltInRegistries.BLOCK)
				if(block instanceof DyedWireBlock dyed && dyed.colour != null)
					map.put(BuiltInRegistries.BLOCK.getKey(dyed).toString(), new Legacy(BuiltInRegistries.BLOCK.getKey(dyed.base()).toString(), dyed.colour));
			legacy = map;
		}
		return map;
	}

	/** Rewrites the dyed wire in a chunk's saved {@code tag}, in place. Cheap when there is none (a look at each palette). */
	public static void rewrite(CompoundTag tag) {
		if(!tag.contains("sections", Tag.TAG_LIST))
			return;
		Map<String, Legacy> legacy = legacy();
		int chunkX = tag.getInt("xPos"), chunkZ = tag.getInt("zPos");
		ListTag sections = tag.getList("sections", Tag.TAG_COMPOUND);
		ListTag entities = null;
		int converted = 0;
		for(int s = 0; s < sections.size(); s++) {
			CompoundTag section = sections.getCompound(s);
			if(!section.contains("block_states", Tag.TAG_COMPOUND))
				continue;
			CompoundTag states = section.getCompound("block_states");
			ListTag palette = states.getList("palette", Tag.TAG_COMPOUND);
			DyeColor[] colourOf = null;
			for(int i = 0; i < palette.size(); i++) {
				CompoundTag entry = palette.getCompound(i);
				Legacy old = legacy.get(entry.getString("Name"));
				if(old == null)
					continue;
				if(colourOf == null)
					colourOf = new DyeColor[palette.size()];
				colourOf[i] = old.colour();
				entry.putString("Name", old.plain()); // Its properties stay: the plain wire has the same ones.
			}
			if(colourOf == null)
				continue;
			if(entities == null)
				entities = tag.getList("block_entities", Tag.TAG_COMPOUND);
			int baseY = section.getByte("Y") * 16;
			long[] data = states.getLongArray("data");
			int bits = palette.size() <= 1 ? 0 : Math.max(4, Mth.ceillog2(palette.size()));
			for(int index = 0; index < 4096; index++) {
				int entry = bits == 0 ? 0 : paletteIndex(data, bits, index);
				if(entry < 0 || entry >= colourOf.length || colourOf[entry] == null)
					continue;
				BlockPos pos = new BlockPos(chunkX * 16 + (index & 15), baseY + (index >> 8), chunkZ * 16 + ((index >> 4) & 15));
				entities.add(WireColours.savedEntity(pos, colourOf[entry]));
				converted++;
			}
		}
		if(entities != null) {
			tag.put("block_entities", entities);
			Radiocraft.LOGGER.debug("Chunk {},{}: {} dyed wires from before 1.14 kept their colour", chunkX, chunkZ, converted);
		}
	}

	/** The palette index at {@code index} in a section's packed data ({@code SimpleBitStorage}: no value spans two longs). */
	static int paletteIndex(long[] data, int bits, int index) {
		int perLong = 64 / bits;
		int at = index / perLong;
		if(at >= data.length)
			return -1;
		return (int)((data[at] >>> ((index % perLong) * bits)) & ((1L << bits) - 1L));
	}
}
