package com.arrl.radiocraft.compat;

import com.arrl.radiocraft.common.init.RadiocraftItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * A backpack mod's manpack upgrade, both ways, anywhere in the grid, keeping every setting, the charge and a MARS mod
 * (2026-11-29; Traveler's Backpack and Sophisticated Backpacks): an HF Manpack and the mod's blank upgrade make the
 * upgrade; the upgrade alone gives the HF Manpack back and leaves the blank upgrade in the grid. Nothing here touches
 * the backpack mods: each gives its own items.
 */
public class ManpackBackpackRecipe extends CustomRecipe {

	private final Supplier<? extends Item> blank, upgrade;
	private final BooleanSupplier active;
	private final Supplier<? extends RecipeSerializer<?>> serializer;

	public ManpackBackpackRecipe(CraftingBookCategory category, Supplier<? extends Item> blank, Supplier<? extends Item> upgrade, BooleanSupplier active,
	                             Supplier<? extends RecipeSerializer<?>> serializer) {
		super(category);
		this.blank = blank;
		this.upgrade = upgrade;
		this.active = active;
		this.serializer = serializer;
	}

	@Override
	public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
		return active.getAsBoolean() && !assemble(input, level.registryAccess()).isEmpty();
	}

	@Override
	public @NotNull ItemStack assemble(@NotNull CraftingInput input, HolderLookup.@NotNull Provider registries) {
		ItemStack manpack = ItemStack.EMPTY, blankStack = ItemStack.EMPTY, upgradeStack = ItemStack.EMPTY;
		for(int i = 0; i < input.size(); i++) {
			ItemStack stack = input.getItem(i);
			if(stack.isEmpty())
				continue;
			if(stack.is(RadiocraftItems.HF_MANPACK.get()) && manpack.isEmpty())
				manpack = stack;
			else if(stack.is(blank.get()) && blankStack.isEmpty())
				blankStack = stack;
			else if(stack.is(upgrade.get()) && upgradeStack.isEmpty())
				upgradeStack = stack;
			else
				return ItemStack.EMPTY;
		}
		if(!manpack.isEmpty() && !blankStack.isEmpty() && upgradeStack.isEmpty())
			return manpack.transmuteCopy(upgrade.get(), 1);
		if(!upgradeStack.isEmpty() && manpack.isEmpty() && blankStack.isEmpty())
			return upgradeStack.transmuteCopy(RadiocraftItems.HF_MANPACK.get(), 1);
		return ItemStack.EMPTY;
	}

	@Override
	public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull CraftingInput input) {
		NonNullList<ItemStack> left = NonNullList.withSize(input.size(), ItemStack.EMPTY);
		for(int i = 0; i < input.size(); i++)
			if(input.getItem(i).is(upgrade.get()))
				left.set(i, new ItemStack(blank.get())); // Taking the radio out gives the blank upgrade back.
		return left;
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return width * height >= 1;
	}

	@Override
	public @NotNull RecipeSerializer<?> getSerializer() {
		return serializer.get();
	}
}
