package com.arrl.radiocraft.mixin;

import com.arrl.radiocraft.common.perf.RcPerf;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Times RadioCraft's block entity tickers for {@code /rcdebug perf} ({@link RcPerf}), grouped by block entity type.
 * Only while a recording runs; otherwise one boolean read per ticking block entity. {@code require = 0}: if an
 * update moves the call, the report simply has no block entity rows.
 */
@Mixin(targets = "net.minecraft.world.level.chunk.LevelChunk$BoundTickingBlockEntity")
public abstract class MixinBoundTickingBlockEntity {

	@WrapOperation(method = "tick", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/entity/BlockEntityTicker;tick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;)V"))
	private <T extends BlockEntity> void radiocraft$timeTicker(BlockEntityTicker<T> ticker, Level level, BlockPos pos, BlockState state, T be, Operation<Void> original) {
		String key;
		if(!RcPerf.timesHere() || (key = RcPerf.keyFor(be.getType())) == null) {
			original.call(ticker, level, pos, state, be);
			return;
		}
		long start = System.nanoTime();
		original.call(ticker, level, pos, state, be);
		RcPerf.add(key, System.nanoTime() - start);
	}
}
