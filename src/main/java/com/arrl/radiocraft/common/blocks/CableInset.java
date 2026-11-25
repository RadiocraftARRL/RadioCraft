package com.arrl.radiocraft.common.blocks;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A device whose drawn body sits back from a full-block shape (2026-11-25: the radio computer's cabinet is a pixel in
 * from each side, and a data wire's stub ended at the block face, a pixel short). Its shape stays a full block, so
 * cable still hugs and climbs it as a solid face; the stub of a floor wire into it runs in this far to meet the body.
 */
public interface CableInset {

	/** How far, in pixels, the body sits back from {@code face} at floor level. */
	int cableInset(BlockState state, Direction face);
}
