package com.arrl.radiocraft.mixin;

import com.arrl.radiocraft.common.blocks.DyedWireBlock;
import com.arrl.radiocraft.common.blocks.VirtualWireState;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A saved dyed wire state (a bundle's strand, a structure template's palette, a 1.13 save) names the dyed block with
 * the wire's properties. The dyed blocks have no properties since 1.14, so they would be dropped: read them on the
 * plain wire instead and give the dyed strand state ({@link VirtualWireState}).
 */
@Mixin(NbtUtils.class)
public abstract class MixinNbtUtilsWireColour {

	@ModifyReturnValue(method = "readBlockState", at = @At("RETURN"))
	private static BlockState radiocraft$dyedStrand(BlockState read, HolderGetter<Block> blocks, CompoundTag tag) {
		if(!(read.getBlock() instanceof DyedWireBlock dyed) || read instanceof VirtualWireState)
			return read;
		CompoundTag plain = tag.copy();
		plain.putString("Name", BuiltInRegistries.BLOCK.getKey(dyed.base()).toString());
		return VirtualWireState.of(dyed, NbtUtils.readBlockState(blocks, plain));
	}
}
