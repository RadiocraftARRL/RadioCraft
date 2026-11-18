package com.arrl.radiocraft.mixin;

import com.arrl.radiocraft.common.blocks.LegacyWireChunks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Dyed wire saved before 1.14 keeps how it was laid and its colour ({@link LegacyWireChunks}). */
@Mixin(ChunkSerializer.class)
public abstract class MixinChunkSerializerWireColour {

	@Inject(method = "read", at = @At("HEAD"))
	private static void radiocraft$legacyDyedWire(ServerLevel level, PoiManager poiManager, RegionStorageInfo regionStorageInfo, ChunkPos pos, CompoundTag tag,
			CallbackInfoReturnable<?> cir) {
		LegacyWireChunks.rewrite(tag);
	}
}
