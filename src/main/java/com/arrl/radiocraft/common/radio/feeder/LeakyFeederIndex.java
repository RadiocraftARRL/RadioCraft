package com.arrl.radiocraft.common.radio.feeder;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.blocks.RadiatingCoaxBlock;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the radiating coax ({@link RadiatingCoaxBlock}) of a level lies, by chunk, for loaded chunks only (2026-11-20).
 * About 8 bytes a block, with no block entity and nothing ticking. It is kept up to date as the cable is placed and
 * broken, and as chunks load (one look at each section's palette, so a chunk with none costs next to nothing) and
 * unload. {@link #version()} goes up on every change, so the runs worked out from it know when they are stale.
 * Server thread only.
 */
@EventBusSubscriber(modid = Radiocraft.MOD_ID)
public final class LeakyFeederIndex {

	private static final Map<ResourceKey<Level>, LeakyFeederIndex> LEVELS = new ConcurrentHashMap<>();

	private final Long2ObjectOpenHashMap<LongOpenHashSet> chunks = new Long2ObjectOpenHashMap<>();
	private int version;
	private int size;

	/** The index of {@code level}. */
	public static LeakyFeederIndex of(ServerLevel level) {
		return LEVELS.computeIfAbsent(level.dimension(), k -> new LeakyFeederIndex());
	}

	/** The index of {@code level} if it has one yet, else null. */
	@Nullable
	public static LeakyFeederIndex peek(ServerLevel level) {
		return LEVELS.get(level.dimension());
	}

	public void add(BlockPos pos) {
		if(chunks.computeIfAbsent(ChunkPos.asLong(pos), k -> new LongOpenHashSet()).add(pos.asLong())) {
			size++;
			version++;
		}
	}

	public void remove(BlockPos pos) {
		long key = ChunkPos.asLong(pos);
		LongOpenHashSet set = chunks.get(key);
		if(set != null && set.remove(pos.asLong())) {
			size--;
			version++;
			if(set.isEmpty())
				chunks.remove(key);
		}
	}

	public boolean contains(BlockPos pos) {
		return contains(pos.asLong());
	}

	public boolean contains(long pos) {
		LongOpenHashSet set = chunks.get(ChunkPos.asLong(BlockPos.getX(pos) >> 4, BlockPos.getZ(pos) >> 4));
		return set != null && set.contains(pos);
	}

	/** The radiating coax in a chunk, or null for none. */
	@Nullable
	public LongSet inChunk(int chunkX, int chunkZ) {
		return chunks.get(ChunkPos.asLong(chunkX, chunkZ));
	}

	/** True when the level has no radiating coax loaded: the feeder's tick does nothing. */
	public boolean isEmpty() {
		return size == 0;
	}

	public int size() {
		return size;
	}

	public int version() {
		return version;
	}

	/**
	 * The radiating coax block nearest {@code (x, y, z)} within {@code range} (straight line, to the block's middle), as
	 * a packed position, or {@link Long#MIN_VALUE} for none.
	 */
	public long nearest(double x, double y, double z, double range) {
		long best = Long.MIN_VALUE;
		double bestSq = range * range;
		int x0 = (int)Math.floor(x - range) >> 4, x1 = (int)Math.floor(x + range) >> 4;
		int z0 = (int)Math.floor(z - range) >> 4, z1 = (int)Math.floor(z + range) >> 4;
		for(int cx = x0; cx <= x1; cx++)
			for(int cz = z0; cz <= z1; cz++) {
				LongOpenHashSet set = chunks.get(ChunkPos.asLong(cx, cz));
				if(set == null)
					continue;
				var it = set.iterator();
				while(it.hasNext()) {
					long p = it.nextLong();
					double dx = BlockPos.getX(p) + 0.5D - x, dy = BlockPos.getY(p) + 0.5D - y, dz = BlockPos.getZ(p) + 0.5D - z;
					double d = dx * dx + dy * dy + dz * dz;
					if(d <= bestSq) {
						bestSq = d;
						best = p;
					}
				}
			}
		return best;
	}

	/** Reads a chunk's radiating coax in as it loads: only sections whose palette may hold it are looked through. */
	void load(LevelChunk chunk) {
		LongOpenHashSet found = null;
		LevelChunkSection[] sections = chunk.getSections();
		ChunkPos at = chunk.getPos();
		for(int i = 0; i < sections.length; i++) {
			LevelChunkSection section = sections[i];
			if(section == null || section.hasOnlyAir() || !section.maybeHas(state -> state.getBlock() instanceof RadiatingCoaxBlock))
				continue;
			int baseY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
			for(int y = 0; y < 16; y++)
				for(int z = 0; z < 16; z++)
					for(int x = 0; x < 16; x++)
						if(section.getBlockState(x, y, z).getBlock() instanceof RadiatingCoaxBlock) {
							if(found == null)
								found = new LongOpenHashSet();
							found.add(BlockPos.asLong(at.getMinBlockX() + x, baseY + y, at.getMinBlockZ() + z));
						}
		}
		LongOpenHashSet old = found == null ? chunks.remove(at.toLong()) : chunks.put(at.toLong(), found);
		if(old != null)
			size -= old.size();
		if(found != null)
			size += found.size();
		if(old != null || found != null)
			version++;
	}

	void unload(ChunkPos at) {
		LongOpenHashSet old = chunks.remove(at.toLong());
		if(old != null) {
			size -= old.size();
			version++;
		}
	}

	@SubscribeEvent
	public static void onChunkLoad(ChunkEvent.Load event) {
		if(event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk && level.getServer().isSameThread())
			of(level).load(chunk);
	}

	@SubscribeEvent
	public static void onChunkUnload(ChunkEvent.Unload event) {
		if(event.getLevel() instanceof ServerLevel level && level.getServer().isSameThread()) {
			LeakyFeederIndex index = peek(level);
			if(index != null)
				index.unload(event.getChunk().getPos());
		}
	}

	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		LEVELS.clear();
	}
}
