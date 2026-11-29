package com.arrl.radiocraft.compat.sophisticatedbackpacks;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.init.RadiocraftTabs;
import com.arrl.radiocraft.compat.ManpackBackpackRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;

import java.util.Optional;

/** Sophisticated Backpacks' Manpack Radio Upgrade and how RadioCraft reaches it in a worn backpack. Only loaded with it installed. */
final class SbManpack {

	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Radiocraft.MOD_ID);
	private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Radiocraft.MOD_ID);

	static final DeferredItem<SbManpackUpgradeItem> UPGRADE = ITEMS.register("sophisticated_manpack_radio_upgrade", SbManpackUpgradeItem::new);
	static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<ManpackBackpackRecipe>> RECIPE = SERIALIZERS.register(
			"sophisticated_manpack_radio_upgrade", () -> new SimpleCraftingRecipeSerializer<>(category ->
					new ManpackBackpackRecipe(category, ModItems.UPGRADE_BASE, UPGRADE, SophisticatedBackpacksCompat::active, SbManpack.RECIPE)));

	private SbManpack() {
	}

	static void register(IEventBus modBus) {
		ITEMS.register(modBus);
		SERIALIZERS.register(modBus);
		modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
			if(event.getTab() == RadiocraftTabs.RADIOCRAFT_TAB.get())
				event.accept(UPGRADE.get());
		});
	}

	static boolean isUpgrade(ItemStack stack) {
		return stack.is(UPGRADE.get());
	}

	/** The upgrade handler of the backpack {@code player} wears on the back, if any. */
	private static Optional<UpgradeHandler> wornUpgrades(Player player) {
		return PlayerInventoryProvider.get().getBackpackFromRendered(player)
				.map(PlayerInventoryProvider.RenderInfo::getBackpack)
				.filter(stack -> !stack.isEmpty())
				.map(stack -> BackpackWrapper.fromStack(stack).getUpgradeHandler());
	}

	static ItemStack find(Player player) {
		return wornUpgrades(player).map(handler -> {
			for(int slot = 0; slot < handler.getSlots(); slot++)
				if(isUpgrade(handler.getStackInSlot(slot)))
					return handler.getStackInSlot(slot).copy();
			return ItemStack.EMPTY;
		}).orElse(ItemStack.EMPTY);
	}

	static boolean save(Player player, ItemStack stack) {
		if(player.level().isClientSide)
			return false;
		return wornUpgrades(player).map(handler -> {
			for(int slot = 0; slot < handler.getSlots(); slot++) {
				if(isUpgrade(handler.getStackInSlot(slot))) {
					handler.setStackInSlot(slot, stack.copyWithCount(1));
					return true;
				}
			}
			return false;
		}).orElse(false);
	}
}
