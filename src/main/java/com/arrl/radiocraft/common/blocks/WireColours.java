package com.arrl.radiocraft.common.blocks;

import com.arrl.radiocraft.common.blockentities.WireColourBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Where a lone dyed wire's colour is (1.14, doc/Plan-1.14.md step 2): the plain wire's state in the chunk and a
 * {@link WireColourBlockEntity} beside it. These turn a position's state into the strand state the cable code uses
 * (a {@link VirtualWireState} of its {@link DyedWireBlock}) and back.
 */
public final class WireColours {

	private WireColours() {}

	/** Each plain wire's colours. Built on first use, after registration. */
	@Nullable
	private static volatile Map<WireBlock, Map<DyeColor, DyedWireBlock>> byBase;

	private static Map<WireBlock, Map<DyeColor, DyedWireBlock>> byBase() {
		Map<WireBlock, Map<DyeColor, DyedWireBlock>> map = byBase;
		if(map == null) {
			map = new HashMap<>();
			for(Block block : BuiltInRegistries.BLOCK)
				if(block instanceof DyedWireBlock dyed && dyed.colour != null)
					map.computeIfAbsent(dyed.base(), b -> new java.util.EnumMap<>(DyeColor.class)).put(dyed.colour, dyed);
			byBase = map;
		}
		return map;
	}

	/** The kind of {@code base} wire dyed {@code colour}: {@code base} itself for null, or if it has no such colour. */
	public static WireBlock kind(WireBlock base, @Nullable DyeColor colour) {
		if(colour == null)
			return base;
		Map<DyeColor, DyedWireBlock> colours = byBase().get(base);
		DyedWireBlock dyed = colours == null ? null : colours.get(colour);
		return dyed == null ? base : dyed;
	}

	/** True if {@code base} comes in colours (power wire, data wire, coax). */
	public static boolean hasColours(WireBlock base) {
		return byBase().containsKey(base);
	}

	/** The plain wire of {@code kind} (itself for a plain wire). */
	public static WireBlock base(WireBlock kind) {
		return kind instanceof DyedWireBlock dyed ? dyed.base() : kind;
	}

	/** The state that goes in the world for {@code strand}: a virtual state's base, else itself. */
	public static BlockState worldState(BlockState strand) {
		return strand instanceof VirtualWireState virtual ? virtual.base() : strand;
	}

	/** {@code worldState} (a plain wire's state) as a strand of {@code kind}. */
	public static BlockState strandState(WireBlock kind, BlockState worldState) {
		if(!(kind instanceof DyedWireBlock dyed))
			return worldState;
		if(worldState.getBlock() == dyed)
			return worldState instanceof VirtualWireState ? worldState : dyed.wireDefault(); // The dyed block itself in the world (see DyedWireBlock#onPlace): unconnected.
		return VirtualWireState.of(dyed, worldState);
	}

	// -------------------- PUTTING ONE IN THE WORLD --------------------

	/**
	 * {@code Level.setBlock} with a dyed strand state ({@code mixin.MixinLevelWireColour}): sets the plain wire's state
	 * through {@code set} with the colour pending, so the block's own {@code onPlace} and its neighbours see it, then
	 * gives the colour block entity the colour. A wire already there of another colour is a recolour: its networks are
	 * left as the old colour and joined as the new one, and its neighbours look again (they join by colour), which a
	 * swap of blocks used to do.
	 */
	public static boolean put(net.minecraft.world.level.Level level, BlockPos pos, VirtualWireState strand, java.util.function.BiPredicate<BlockPos, BlockState> set) {
		return put(level, pos, strand.kind(), strand.base(), set);
	}

	/**
	 * Puts the strand state {@code strand} (a dyed one, or plain wire) in the world at {@code pos}: as
	 * {@code Level.setBlock}, except that plain wire over a dyed wire makes it plain (a plain state set on a dyed wire
	 * otherwise keeps its colour: a bucket of water, a shape update). Returns whether anything changed.
	 */
	public static boolean place(net.minecraft.world.level.Level level, BlockPos pos, BlockState strand, int flags) {
		if(strand instanceof VirtualWireState || !(strand.getBlock() instanceof WireBlock wire) || !hasColours(wire))
			return level.setBlock(pos, strand, flags);
		return put(level, pos, wire, strand, (p, s) -> level.setBlock(p, s, flags));
	}

	private static boolean put(net.minecraft.world.level.Level level, BlockPos pos, WireBlock kind, BlockState world, java.util.function.BiPredicate<BlockPos, BlockState> set) {
		pos = pos.immutable();
		BlockState current = level.getBlockState(pos);
		WireBlock was = current.getBlock() == world.getBlock() ? kindAt(level, pos, (WireBlock)current.getBlock()) : null;
		boolean recolour = was != null && was != kind;
		if(recolour && !level.isClientSide)
			was.strandRemoved(level, pos, strandState(was, current), java.util.Set.of(new Strand(pos, was)));
		Map.Entry<BlockPos, DyeColor> before = pend(pos, kind.colour);
		boolean changed;
		try {
			changed = set.test(pos, world);
			BlockState now = level.getBlockState(pos);
			if(now.getBlock() == world.getBlock()) {
				if(level.getBlockEntity(pos) instanceof WireColourBlockEntity entity) {
					if(kind.colour == null)
						level.removeBlockEntity(pos);
					else
						entity.setColour(kind.colour);
				}
				else if(kind.colour != null)
					level.setBlockEntity(new WireColourBlockEntity(pos, now, kind.colour));
			}
		}
		finally {
			unpend(pos, before);
		}
		if(recolour) {
			BlockState now = level.getBlockState(pos);
			if(!level.isClientSide)
				kind.strandPlaced(level, pos, strandState(kind, now));
			if(kind.colour == null) // The block entity is gone: the clients learn it from the block.
				level.sendBlockUpdated(pos, now, now, Block.UPDATE_ALL);
			now.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
			level.updateNeighborsAt(pos, now.getBlock());
			changed = true;
		}
		return changed;
	}

	/**
	 * {@code WorldGenRegion.setBlock} with a dyed strand state (a structure being generated,
	 * {@code mixin.MixinWorldGenRegionWireColour}): the plain wire's state, and the colour's block entity, or its saved
	 * form for a chunk still being generated.
	 */
	public static boolean putInGeneration(net.minecraft.world.level.LevelAccessor region, net.minecraft.world.level.chunk.ChunkAccess chunk, BlockPos pos,
			VirtualWireState strand, java.util.function.BiPredicate<BlockPos, BlockState> set) {
		pos = pos.immutable();
		Map.Entry<BlockPos, DyeColor> before = pend(pos, strand.kind().colour);
		boolean changed;
		try {
			changed = set.test(pos, strand.base());
		}
		finally {
			unpend(pos, before);
		}
		if(chunk.getBlockState(pos).getBlock() != strand.base().getBlock())
			return changed;
		if(chunk instanceof net.minecraft.world.level.chunk.LevelChunk) {
			if(!(chunk.getBlockEntity(pos) instanceof WireColourBlockEntity))
				chunk.setBlockEntity(new WireColourBlockEntity(pos, strand.base(), strand.kind().colour));
		}
		else
			chunk.setBlockEntityNbt(savedEntity(pos, strand.kind().colour));
		return changed;
	}

	/** The saved form of a colour block entity at {@code pos}. */
	public static net.minecraft.nbt.CompoundTag savedEntity(BlockPos pos, DyeColor colour) {
		net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
		tag.putString("id", com.arrl.radiocraft.Radiocraft.MOD_ID + ":wire_colour");
		tag.putInt("x", pos.getX());
		tag.putInt("y", pos.getY());
		tag.putInt("z", pos.getZ());
		tag.putString("colour", colour.getSerializedName());
		return tag;
	}

	// -------------------- AT A POSITION --------------------

	/**
	 * The colour being put at a position by a {@code Level.setBlock} under way on this thread: the block entity is made
	 * after the block's own {@code onPlace} runs, and a recoloured wire's after its neighbours have looked at it.
	 */
	private static final ThreadLocal<Map<BlockPos, DyeColor>> PENDING = ThreadLocal.withInitial(HashMap::new);

	/** Marks {@code colour} (null for plain) as going in at {@code pos}; returns what was marked before, to restore. */
	public static Map.Entry<BlockPos, DyeColor> pend(BlockPos pos, @Nullable DyeColor colour) {
		Map<BlockPos, DyeColor> pending = PENDING.get();
		boolean had = pending.containsKey(pos);
		DyeColor before = pending.put(pos.immutable(), colour);
		return had ? new java.util.AbstractMap.SimpleImmutableEntry<>(pos, before) : null;
	}

	/** Undoes {@link #pend}, given what it returned. */
	public static void unpend(BlockPos pos, @Nullable Map.Entry<BlockPos, DyeColor> before) {
		Map<BlockPos, DyeColor> pending = PENDING.get();
		if(before == null)
			pending.remove(pos);
		else
			pending.put(pos, before.getValue());
	}

	/** The colour pending at {@code pos} on this thread (see {@link #pend}), null for none or plain. */
	@Nullable
	public static DyeColor pendingColour(BlockPos pos) {
		Map<BlockPos, DyeColor> pending = PENDING.get();
		return pending.isEmpty() ? null : pending.get(pos);
	}

	/** True if a colour (or plain) is pending at {@code pos}, and {@code out[0]} what it is. */
	static boolean pending(BlockPos pos, DyeColor[] out) {
		Map<BlockPos, DyeColor> pending = PENDING.get();
		if(pending.isEmpty() || !pending.containsKey(pos))
			return false;
		out[0] = pending.get(pos);
		return true;
	}

	/** The client's main thread, once known: where chunks from the server are put into the client's world. */
	@Nullable
	private static volatile Thread clientThread;

	/** Called on the client's main thread at start-up. */
	public static void markClientThread() {
		clientThread = Thread.currentThread();
	}

	/** True on the client's main thread. */
	static boolean onClientThread() {
		return Thread.currentThread() == clientThread;
	}

	/** The colour of the lone wire at {@code pos} (null for plain, or no wire). */
	@Nullable
	public static DyeColor colourAt(BlockGetter level, BlockPos pos) {
		DyeColor[] pending = new DyeColor[1];
		if(pending(pos, pending))
			return pending[0];
		return level.getBlockEntity(pos) instanceof WireColourBlockEntity entity ? entity.colour() : null;
	}

	/** The kind of the lone wire whose world state is {@code state} at {@code pos}: its colour's, or the block. */
	public static WireBlock kindAt(BlockGetter level, BlockPos pos, WireBlock block) {
		if(block instanceof DyedWireBlock || !hasColours(block))
			return block;
		return kind(block, colourAt(level, pos));
	}

	/** The strand state of the lone wire at {@code pos} whose world state is {@code state}. */
	public static BlockState strandAt(BlockGetter level, BlockPos pos, BlockState state) {
		if(!(state.getBlock() instanceof WireBlock wire) || state instanceof VirtualWireState)
			return state;
		return strandState(kindAt(level, pos, wire), state);
	}
}
