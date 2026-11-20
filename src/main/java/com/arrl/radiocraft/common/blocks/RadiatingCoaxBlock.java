package com.arrl.radiocraft.common.blocks;

import com.arrl.radiocraft.common.radio.feeder.LeakyFeederIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * Radiating coax, the leaky feeder (2026-11-20): coax with slots in its shield. It joins plain coax and carries a radio's
 * signal like it, and on VHF it also leaks a little all along its length, so handhelds a few blocks from it are
 * coupled to whatever is on its coax: a radio or repeater, or with no radio an antenna at the far end
 * ({@link com.arrl.radiocraft.common.radio.feeder.LeakyFeeders}). It has no block entity and does not tick: where it lies
 * is kept in a per-chunk index ({@link LeakyFeederIndex}), and it only does anything while a handheld is near it.
 * Thicker than coax (3 px), and it never goes in a bundle.
 */
public class RadiatingCoaxBlock extends WireBlock {

	public RadiatingCoaxBlock(Properties properties) {
		super(properties, false, false);
	}

	@Override
	public double width() {
		return 3.0D;
	}

	@Override
	public void onPlace(@NotNull BlockState state, Level level, @NotNull BlockPos pos, @NotNull BlockState oldState, boolean isMoving) {
		super.onPlace(state, level, pos, oldState, isMoving);
		if(level instanceof ServerLevel server && !oldState.is(this))
			LeakyFeederIndex.of(server).add(pos);
	}

	@Override
	public void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean isMoving) {
		if(level instanceof ServerLevel server && !newState.is(this))
			LeakyFeederIndex.of(server).remove(pos);
		super.onRemove(state, level, pos, newState, isMoving);
	}
}
