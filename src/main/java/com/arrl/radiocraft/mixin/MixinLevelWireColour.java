package com.arrl.radiocraft.mixin;

import com.arrl.radiocraft.common.blocks.VirtualWireState;
import com.arrl.radiocraft.common.blocks.WireColours;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * A dyed wire's strand state put in the world becomes the plain wire's state and a colour block entity
 * ({@link WireColours#put}, 1.14): the dyed colours have no block states of their own, and their strand states
 * ({@link VirtualWireState}) have no id to go in a chunk.
 */
@Mixin(Level.class)
public abstract class MixinLevelWireColour {

	@WrapMethod(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z")
	private boolean radiocraft$wireColour(BlockPos pos, BlockState state, int flags, int recursionLeft, Operation<Boolean> original) {
		if(!(state instanceof VirtualWireState strand))
			return original.call(pos, state, flags, recursionLeft);
		return WireColours.put((Level)(Object)this, pos, strand, (p, s) -> original.call(p, s, flags, recursionLeft));
	}
}
