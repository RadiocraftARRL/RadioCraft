package com.arrl.radiocraft.compat.travelersbackpack;

import com.arrl.radiocraft.common.init.RadiocraftItems;
import com.tiviacz.travelersbackpack.init.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Both ways, anywhere in the grid, keeping every setting, the charge and a MARS mod:
 * <ul>
 * <li>an HF Manpack and a Blank Upgrade make a Manpack Radio Upgrade;</li>
 * <li>a Manpack Radio Upgrade alone gives the HF Manpack back, and the Blank Upgrade is left in the grid.</li>
 * </ul>
 */
public class ManpackUpgradeRecipe extends CustomRecipe {

	public ManpackUpgradeRecipe(CraftingBookCategory category) {
		super(category);
	}

	@Override
	public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
		return TravelersBackpackCompat.active() && !assemble(input, level.registryAccess()).isEmpty();
	}

	@Override
	public @NotNull ItemStack assemble(@NotNull CraftingInput input, HolderLookup.@NotNull Provider registries) {
		ItemStack manpack = ItemStack.EMPTY, blank = ItemStack.EMPTY, upgrade = ItemStack.EMPTY;
		for(int i = 0; i < input.size(); i++) {
			ItemStack stack = input.getItem(i);
			if(stack.isEmpty())
				continue;
			if(stack.is(RadiocraftItems.HF_MANPACK.get()) && manpack.isEmpty())
				manpack = stack;
			else if(stack.is(ModItems.BLANK_UPGRADE.get()) && blank.isEmpty())
				blank = stack;
			else if(TbManpack.isUpgrade(stack) && upgrade.isEmpty())
				upgrade = stack;
			else
				return ItemStack.EMPTY;
		}
		if(!manpack.isEmpty() && !blank.isEmpty() && upgrade.isEmpty())
			return manpack.transmuteCopy(TbManpack.UPGRADE.get(), 1);
		if(!upgrade.isEmpty() && manpack.isEmpty() && blank.isEmpty())
			return upgrade.transmuteCopy(RadiocraftItems.HF_MANPACK.get(), 1);
		return ItemStack.EMPTY;
	}

	@Override
	public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull CraftingInput input) {
		NonNullList<ItemStack> left = NonNullList.withSize(input.size(), ItemStack.EMPTY);
		for(int i = 0; i < input.size(); i++)
			if(TbManpack.isUpgrade(input.getItem(i)))
				left.set(i, new ItemStack(ModItems.BLANK_UPGRADE.get())); // Taking the radio out gives the upgrade card back.
		return left;
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return width * height >= 1;
	}

	@Override
	public @NotNull RecipeSerializer<?> getSerializer() {
		return TbManpack.RECIPE.get();
	}
}
