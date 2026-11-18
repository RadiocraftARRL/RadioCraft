package com.arrl.radiocraft.mixin;

import com.arrl.radiocraft.common.blocks.VirtualWireState;
import com.arrl.radiocraft.common.blocks.WireColours;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/** As {@link MixinLevelWireColour}, for a structure being generated: a dyed wire in it is the plain wire and its colour. */
@Mixin(WorldGenRegion.class)
public abstract class MixinWorldGenRegionWireColour {

	@WrapMethod(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z")
	private boolean radiocraft$wireColour(BlockPos pos, BlockState state, int flags, int recursionLeft, Operation<Boolean> original) {
		if(!(state instanceof VirtualWireState strand))
			return original.call(pos, state, flags, recursionLeft);
		WorldGenRegion region = (WorldGenRegion)(Object)this;
		return WireColours.putInGeneration(region, region.getChunk(pos), pos, strand, (p, s) -> original.call(p, s, flags, recursionLeft));
	}
}
