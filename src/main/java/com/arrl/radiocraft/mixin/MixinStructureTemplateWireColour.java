package com.arrl.radiocraft.mixin;

import com.arrl.radiocraft.common.blocks.WireBlock;
import com.arrl.radiocraft.common.blocks.WireColours;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/**
 * A structure saved from the world since 1.14 holds a lone dyed wire as the plain wire with its colour block entity:
 * the colour block entity is only made by putting the dyed strand state in ({@link WireColours#put}), so place it as
 * that.
 */
@Mixin(StructureTemplate.class)
public abstract class MixinStructureTemplateWireColour {

	@ModifyReturnValue(method = "processBlockInfos(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructurePlaceSettings;Ljava/util/List;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;)Ljava/util/List;",
			at = @At("RETURN"))
	private static List<StructureTemplate.StructureBlockInfo> radiocraft$dyedWires(List<StructureTemplate.StructureBlockInfo> infos) {
		List<StructureTemplate.StructureBlockInfo> out = null;
		for(int i = 0; i < infos.size(); i++) {
			StructureTemplate.StructureBlockInfo info = infos.get(i);
			if(info.nbt() == null || !(info.state().getBlock() instanceof WireBlock wire) || !info.nbt().getString("id").endsWith(":wire_colour"))
				continue;
			DyeColor colour = DyeColor.byName(info.nbt().getString("colour"), null);
			if(out == null)
				out = new ArrayList<>(infos);
			out.set(i, new StructureTemplate.StructureBlockInfo(info.pos(), WireColours.strandState(WireColours.kind(wire, colour), info.state()), null));
		}
		return out == null ? infos : out;
	}
}
