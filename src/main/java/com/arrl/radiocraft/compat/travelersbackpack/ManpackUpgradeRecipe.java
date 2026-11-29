package com.arrl.radiocraft.compat.travelersbackpack;

import com.arrl.radiocraft.compat.ManpackBackpackRecipe;
import com.tiviacz.travelersbackpack.init.ModItems;
import net.minecraft.world.item.crafting.CraftingBookCategory;

/** Traveler's Backpack's manpack upgrade recipe: an HF Manpack and its Blank Upgrade, both ways ({@link ManpackBackpackRecipe}). */
public class ManpackUpgradeRecipe extends ManpackBackpackRecipe {

	public ManpackUpgradeRecipe(CraftingBookCategory category) {
		super(category, ModItems.BLANK_UPGRADE, TbManpack.UPGRADE, TravelersBackpackCompat::active, TbManpack.RECIPE);
	}
}
