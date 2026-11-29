package com.arrl.radiocraft.compat.travelersbackpack;

import com.arrl.radiocraft.Radiocraft;
import com.tiviacz.travelersbackpack.capability.AttachmentUtils;
import com.tiviacz.travelersbackpack.components.BackpackContainerContents;
import com.tiviacz.travelersbackpack.init.ModDataComponents;
import com.tiviacz.travelersbackpack.inventory.BackpackWrapper;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Manpack Radio Upgrade and how RadioCraft reaches it in a worn backpack. Only loaded with Traveler's Backpack
 * installed (see {@link TravelersBackpackCompat}).
 */
final class TbManpack {

	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Radiocraft.MOD_ID);
	private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Radiocraft.MOD_ID);

	static final DeferredItem<ManpackRadioUpgradeItem> UPGRADE = ITEMS.register("manpack_radio_upgrade",
			() -> new ManpackRadioUpgradeItem(new Item.Properties().stacksTo(1)));
	static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<ManpackUpgradeRecipe>> RECIPE = SERIALIZERS.register(
			"manpack_radio_upgrade", () -> new SimpleCraftingRecipeSerializer<>(ManpackUpgradeRecipe::new));

	private TbManpack() {
	}

	static void register(IEventBus modBus) {
		ITEMS.register(modBus);
		SERIALIZERS.register(modBus);
		modBus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) -> {
			if(event.getTab() == com.arrl.radiocraft.common.init.RadiocraftTabs.RADIOCRAFT_TAB.get())
				event.accept(UPGRADE.get());
		});
	}

	static boolean isUpgrade(ItemStack stack) {
		return stack.is(UPGRADE.get());
	}

	/** A copy of the upgrade in the worn backpack's upgrade slots, read from the backpack's own data (cheap, either side). */
	static ItemStack find(Player player) {
		ItemStack backpack = AttachmentUtils.getWearingBackpack(player);
		if(backpack.isEmpty())
			return ItemStack.EMPTY;
		BackpackContainerContents upgrades = backpack.get(ModDataComponents.UPGRADES.get());
		if(upgrades == null)
			return ItemStack.EMPTY;
		for(ItemStack stack : upgrades.getItems())
			if(isUpgrade(stack))
				return stack.copy();
		return ItemStack.EMPTY;
	}

	/** Puts {@code stack} in the upgrade's slot of the worn backpack, through the backpack's handler so it is saved and synced. */
	static boolean save(Player player, ItemStack stack) {
		if(player.level().isClientSide)
			return false;
		BackpackWrapper wrapper = AttachmentUtils.getBackpackWrapper(player, AttachmentUtils.UPGRADES_ONLY.get());
		if(wrapper == null)
			return false;
		ItemStackHandler handler = wrapper.getUpgrades();
		for(int slot = 0; slot < handler.getSlots(); slot++) {
			if(isUpgrade(handler.getStackInSlot(slot))) {
				handler.setStackInSlot(slot, stack.copyWithCount(1));
				return true;
			}
		}
		return false;
	}
}
