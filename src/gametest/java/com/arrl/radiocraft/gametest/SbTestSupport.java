package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.common.datacomponents.ManpackState;
import com.arrl.radiocraft.common.init.RadiocraftDataComponent;
import com.arrl.radiocraft.common.init.RadiocraftItems;
import com.arrl.radiocraft.common.radio.voice.handheld.ManpackRadio;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;

import java.util.List;
import java.util.UUID;

/** The parts of {@link SophisticatedBackpacksGameTests} that use the mod's classes: only loaded with it installed. */
final class SbTestSupport {

	private static final float FREQUENCY = 14_230_000.0F;

	private SbTestSupport() {
	}

	private static Item upgradeItem() {
		return BuiltInRegistries.ITEM.get(Radiocraft.id("sophisticated_manpack_radio_upgrade"));
	}

	static void wornIsTheManpack(GameTestHelper helper) {
		ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "sbpacker"));
		ItemStack backpack = new ItemStack(ModItems.BACKPACK.get());
		player.setItemSlot(EquipmentSlot.CHEST, backpack);
		var wrapper = BackpackWrapper.fromStack(player.getItemBySlot(EquipmentSlot.CHEST));
		wrapper.setSlotNumbers(27, 1); // As crafting a leather backpack does: a stack made in code has none yet.
		wrapper.getInventoryHandler(); // Opening it gives it its contents (until then its upgrade slots are a no-op).
		UpgradeHandler upgrades = BackpackWrapper.fromStack(player.getItemBySlot(EquipmentSlot.CHEST)).getUpgradeHandler();
		helper.assertTrue(upgrades.getSlots() > 0, "the backpack has no upgrade slots");
		ItemStack upgrade = new ItemStack(upgradeItem());
		upgrade.set(RadiocraftDataComponent.MANPACK_STATE.get(), ManpackState.fresh(ManpackState.CAPACITY));
		upgrades.setStackInSlot(0, upgrade);

		ItemStack found = ManpackRadio.find(player);
		helper.assertTrue(found.is(upgradeItem()), "the worn backpack's upgrade is not the manpack: " + found);
		ManpackRadio.setState(player, found, ManpackRadio.stateOf(found).withFrequency(FREQUENCY).withOn(true));
		ManpackState again = ManpackRadio.stateOf(ManpackRadio.find(player));
		helper.assertTrue(again.frequency() == FREQUENCY && again.on(), "the setting did not stay in the backpack: " + again);

		boolean saved = RadiocraftServerConfig.INTEGRATION_SOPHISTICATED_BACKPACKS.get();
		try {
			RadiocraftServerConfig.INTEGRATION_SOPHISTICATED_BACKPACKS.set(false);
			helper.assertTrue(ManpackRadio.find(player).isEmpty(), "switched off, the backpack is still a manpack");
		}
		finally {
			RadiocraftServerConfig.INTEGRATION_SOPHISTICATED_BACKPACKS.set(saved);
		}
	}

	static void craftsBothWays(GameTestHelper helper) {
		RecipeHolder<?> holder = helper.getLevel().getRecipeManager().byKey(Radiocraft.id("sophisticated_manpack_radio_upgrade")).orElse(null);
		helper.assertTrue(holder != null && holder.value() instanceof CraftingRecipe, "the recipe is not loaded (its mod_loaded condition)");
		CraftingRecipe recipe = (CraftingRecipe)holder.value();
		helper.assertTrue(recipe.getType() == RecipeType.CRAFTING, "not a crafting recipe");
		ItemStack manpack = new ItemStack(RadiocraftItems.HF_MANPACK.get());
		manpack.set(RadiocraftDataComponent.MANPACK_STATE.get(), ManpackState.fresh(ManpackState.CAPACITY).withFrequency(FREQUENCY));
		CraftingInput in = CraftingInput.of(2, 1, List.of(manpack, new ItemStack(ModItems.UPGRADE_BASE.get())));
		helper.assertTrue(recipe.matches(in, helper.getLevel()), "manpack + upgrade base does not match");
		ItemStack upgrade = recipe.assemble(in, helper.getLevel().registryAccess());
		helper.assertTrue(upgrade.is(upgradeItem()) && ManpackRadio.stateOf(upgrade).frequency() == FREQUENCY, "did not make the upgrade: " + upgrade);
		CraftingInput back = CraftingInput.of(1, 1, List.of(upgrade));
		ItemStack out = recipe.assemble(back, helper.getLevel().registryAccess());
		helper.assertTrue(out.is(RadiocraftItems.HF_MANPACK.get()) && ManpackRadio.stateOf(out).frequency() == FREQUENCY, "did not give the manpack back: " + out);
		helper.assertTrue(recipe.getRemainingItems(back).get(0).is(ModItems.UPGRADE_BASE.get()), "the upgrade base was not left in the grid");
	}
}
