package com.arrl.radiocraft.mixin;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.blocks.VirtualWireState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The last guard for a dyed strand state ({@link VirtualWireState}) reaching a chunk some way other than
 * {@code Level.setBlock} or a generating structure: it has no id, so the chunk could not be saved or sent. It goes in as
 * the plain wire (its colour is lost), and is logged once.
 */
@Mixin(LevelChunkSection.class)
public abstract class MixinLevelChunkSectionWireColour {

	@Unique
	private static boolean radiocraft$warned;

	@ModifyVariable(method = "setBlockState(IIILnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;",
			at = @At("HEAD"), argsOnly = true)
	private BlockState radiocraft$noVirtualStates(BlockState state) {
		if(!(state instanceof VirtualWireState strand))
			return state;
		if(!radiocraft$warned) {
			radiocraft$warned = true;
			Radiocraft.LOGGER.warn("A dyed wire state reached a chunk directly ({}); placed as plain wire", state, new Throwable());
		}
		return strand.base();
	}
}
