package com.arrl.radiocraft.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * A colour of power wire, data wire or coax (1.14, doc/Plan-1.14.md step 2): the kind every cable rule compares
 * ({@link WireBlock#joins}, the bundle's strands, the network walk), with no block state properties of its own. Its
 * strands are {@link VirtualWireState}s over states of the plain wire ({@link #base}); in the world a lone dyed wire is
 * the plain wire's state with a {@code WireColourBlockEntity} saying its colour.
 * <p>
 * Still registered, under the id it had when each colour was a block of its own with every wire property: its item
 * places it, a bundle saves its strands by its name, and 1.13 worlds name it in their chunks (converted as they load,
 * {@code mixin.MixinChunkSerializer}). One that reaches the world anyway ({@code /setblock}, a structure from elsewhere)
 * turns into the plain wire and its colour where it lands.
 */
public class DyedWireBlock extends WireBlock {

	private final Supplier<? extends WireBlock> base;

	public DyedWireBlock(Properties properties, boolean isPower, boolean isData, DyeColor colour, Supplier<? extends WireBlock> base) {
		super(properties, isPower, isData, false, colour);
		this.base = base;
	}

	/** The plain wire of this kind (power wire, data wire or coax): whose states this colour's strands use. */
	public WireBlock base() {
		return base.get();
	}

	@Override
	protected void createBlockStateDefinition(@NotNull StateDefinition.Builder<Block, BlockState> builder) {
		// None: the strand's values live on the plain wire's state (VirtualWireState).
	}

	@Override
	public BlockState wireDefault() {
		return VirtualWireState.of(this, base().defaultBlockState());
	}

	/**
	 * The block itself in the world ({@code /setblock}, a structure from elsewhere; it never is otherwise): becomes the
	 * plain wire, worked out from its neighbours, and this colour, at once.
	 */
	@Override
	public void onPlace(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState oldState, boolean isMoving) {
		if(state instanceof VirtualWireState) {
			super.onPlace(state, level, pos, oldState, isMoving);
			return;
		}
		if(!level.isClientSide)
			level.setBlock(pos, getBlockState(level, pos, false), Block.UPDATE_ALL);
	}

	/** Until then (its own state has none of the wire properties): a small lump, left as it is. */
	@Override
	public @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
		return state instanceof VirtualWireState ? super.getShape(state, level, pos, context) : LUMP;
	}

	@Override
	public @NotNull BlockState updateShape(@NotNull BlockState state, @NotNull Direction direction, @NotNull BlockState neighborState,
			@NotNull LevelAccessor level, @NotNull BlockPos pos, @NotNull BlockPos neighborPos) {
		return state instanceof VirtualWireState ? super.updateShape(state, direction, neighborState, level, pos, neighborPos) : state;
	}

	private static final VoxelShape LUMP = Block.box(6.0D, 0.0D, 6.0D, 10.0D, 2.0D, 10.0D);
}
