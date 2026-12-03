package com.arrl.radiocraft.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * A tower's red obstruction light, after a 300 mm TWR beacon: as thin as the thin tower beam, lit while it has a
 * redstone signal (a Tower Beacon Controller under it blinks it 2 s on, 2 s off). Lit, it gives light level
 * {@link #LIGHT}, half again a redstone torch's 7, and its glass glows full bright. Unlike the redstone lamp it goes out
 * at once, so the blink is crisp. It points away from the face it
 * was placed against ({@link #FACING}), and a beam at its base reaches into it ({@link TowerBeamBlock#attachesTo}).
 */
public class TowerBeaconBlock extends Block {

	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	/** The way the cap points; the base is on the opposite face. */
	public static final DirectionProperty FACING = BlockStateProperties.FACING;
	/** Light level when lit: a redstone torch's 7, half again (10.5, rounded up). */
	public static final int LIGHT = 11;
	private static final Map<Direction, VoxelShape> SHAPES = Map.of(
			Direction.UP, Block.box(5.5D, 0.0D, 5.5D, 10.5D, 14.0D, 10.5D),
			Direction.DOWN, Block.box(5.5D, 2.0D, 5.5D, 10.5D, 16.0D, 10.5D),
			Direction.NORTH, Block.box(5.5D, 5.5D, 2.0D, 10.5D, 10.5D, 16.0D),
			Direction.SOUTH, Block.box(5.5D, 5.5D, 0.0D, 10.5D, 10.5D, 14.0D),
			Direction.WEST, Block.box(2.0D, 5.5D, 5.5D, 16.0D, 10.5D, 10.5D),
			Direction.EAST, Block.box(0.0D, 5.5D, 5.5D, 14.0D, 10.5D, 10.5D));

	@SuppressWarnings("this-escape")
	public TowerBeaconBlock(Properties properties) {
		super(properties.lightLevel(state -> state.getValue(LIT) ? LIGHT : 0));
		registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(FACING, Direction.UP));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.@NotNull Builder<Block, BlockState> builder) {
		builder.add(LIT, FACING);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(@NotNull BlockPlaceContext context) {
		return defaultBlockState()
				.setValue(FACING, context.getClickedFace())
				.setValue(LIT, context.getLevel().hasNeighborSignal(context.getClickedPos()));
	}

	@Override
	protected @NotNull BlockState rotate(@NotNull BlockState state, @NotNull Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected @NotNull BlockState mirror(@NotNull BlockState state, @NotNull Mirror mirror) {
		return rotate(state, mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected void neighborChanged(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Block neighbor,
								   @NotNull BlockPos neighborPos, boolean movedByPiston) {
		if(level.isClientSide)
			return;
		boolean powered = level.hasNeighborSignal(pos);
		if(powered != state.getValue(LIT))
			level.setBlock(pos, state.setValue(LIT, powered), Block.UPDATE_CLIENTS);
	}

	@Override
	protected void onPlace(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState oldState, boolean movedByPiston) {
		if(!level.isClientSide && !oldState.is(this) && level.hasNeighborSignal(pos) != state.getValue(LIT))
			level.setBlock(pos, state.setValue(LIT, level.hasNeighborSignal(pos)), Block.UPDATE_CLIENTS);
	}

	@Override
	protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}
}