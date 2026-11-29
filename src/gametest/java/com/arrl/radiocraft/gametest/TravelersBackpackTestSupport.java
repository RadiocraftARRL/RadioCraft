package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.common.datacomponents.ManpackState;
import com.arrl.radiocraft.common.init.RadiocraftDataComponent;
import com.arrl.radiocraft.common.init.RadiocraftItems;
import com.arrl.radiocraft.common.radio.voice.handheld.ManpackRadio;
import com.arrl.radiocraft.compat.travelersbackpack.ManpackUpgradeRecipe;
import com.tiviacz.travelersbackpack.TravelersBackpack;
import com.tiviacz.travelersbackpack.capability.AttachmentUtils;
import top.theillusivec4.curios.api.CuriosApi;
import com.tiviacz.travelersbackpack.init.ModItems;
import com.tiviacz.travelersbackpack.inventory.BackpackWrapper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import com.mojang.authlib.GameProfile;

import java.util.List;
import java.util.UUID;

/** The parts of {@link TravelersBackpackGameTests} that use Traveler's Backpack's classes: only loaded with it installed. */
final class TravelersBackpackTestSupport {

	private static final float FREQUENCY = 14_230_000.0F; // 20m SSTV calling.

	private TravelersBackpackTestSupport() {
	}

	private static Item upgradeItem() {
		return BuiltInRegistries.ITEM.get(Radiocraft.id("manpack_radio_upgrade"));
	}

	/** A player wearing a standard backpack with the upgrade (in state {@code state}) in its first upgrade slot. */
	private static ServerPlayer wearing(GameTestHelper helper, ManpackState state) {
		// A fake player: a mock one's connection refuses the packets Curios and the backpack send when it is worn.
		ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "backpacker"));
		helper.assertFalse(AttachmentUtils.isWearingBackpack(player), "already wearing a backpack");
		ItemStack backpack = new ItemStack(ModItems.STANDARD_TRAVELERS_BACKPACK.get());
		if(TravelersBackpack.enableCurios()) // Its back slot integration (on with Curios installed): worn in Curios' back slot.
			CuriosApi.getCuriosInventory(player).orElseThrow().setEquippedCurio("back", 0, backpack);
		else
			AttachmentUtils.equipBackpack(player, backpack);
		helper.assertTrue(AttachmentUtils.isWearingBackpack(player), "could not wear the backpack");
		BackpackWrapper wrapper = AttachmentUtils.getBackpackWrapper(player, AttachmentUtils.UPGRADES_ONLY.get());
		helper.assertTrue(wrapper != null && wrapper.getUpgrades().getSlots() > 0, "the backpack has no upgrade slots");
		ItemStack upgrade = new ItemStack(upgradeItem());
		upgrade.set(RadiocraftDataComponent.MANPACK_STATE.get(), state);
		wrapper.getUpgrades().setStackInSlot(0, upgrade);
		return player;
	}

	static void wornBackpackIsTheManpack(GameTestHelper helper) {
		ServerPlayer player = wearing(helper, ManpackState.fresh(ManpackState.CAPACITY));
		ItemStack found = ManpackRadio.find(player);
		helper.assertTrue(found.is(upgradeItem()), "the worn backpack's upgrade is not the manpack: " + found);
		ManpackRadio.setState(player, found, ManpackRadio.stateOf(found).withFrequency(FREQUENCY).withOn(true));
		ItemStack again = ManpackRadio.find(player);
		helper.assertTrue(ManpackRadio.stateOf(again).frequency() == FREQUENCY && ManpackRadio.stateOf(again).on(),
				"the setting did not stay in the backpack: " + ManpackRadio.stateOf(again));
		found.set(RadiocraftDataComponent.MANPACK_STATE.get(), ManpackRadio.stateOf(found).withOn(false)); // A copy:
		helper.assertTrue(ManpackRadio.stateOf(ManpackRadio.find(player)).on(), "changing the copy changed the backpack");
	}

	static void craftsBothWays(GameTestHelper helper) {
		ManpackUpgradeRecipe recipe = new ManpackUpgradeRecipe(CraftingBookCategory.MISC);
		ItemStack manpack = new ItemStack(RadiocraftItems.HF_MANPACK.get());
		manpack.set(RadiocraftDataComponent.MANPACK_STATE.get(), ManpackState.fresh(ManpackState.CAPACITY).withFrequency(FREQUENCY));
		CraftingInput in = CraftingInput.of(2, 1, List.of(manpack, new ItemStack(ModItems.BLANK_UPGRADE.get())));
		helper.assertTrue(recipe.matches(in, helper.getLevel()), "manpack + blank upgrade does not match");
		ItemStack upgrade = recipe.assemble(in, helper.getLevel().registryAccess());
		helper.assertTrue(upgrade.is(upgradeItem()) && ManpackRadio.stateOf(upgrade).frequency() == FREQUENCY,
				"did not make the upgrade with the manpack's settings: " + upgrade);
		helper.assertFalse(recipe.matches(CraftingInput.of(1, 1, List.of(manpack)), helper.getLevel()), "a manpack alone matched");

		CraftingInput back = CraftingInput.of(1, 1, List.of(upgrade));
		helper.assertTrue(recipe.matches(back, helper.getLevel()), "the upgrade alone does not match");
		ItemStack out = recipe.assemble(back, helper.getLevel().registryAccess());
		helper.assertTrue(out.is(RadiocraftItems.HF_MANPACK.get()) && ManpackRadio.stateOf(out).frequency() == FREQUENCY,
				"did not give the manpack back with its settings: " + out);
		helper.assertTrue(recipe.getRemainingItems(back).get(0).is(ModItems.BLANK_UPGRADE.get()), "the blank upgrade was not left in the grid");
		helper.assertTrue(helper.getLevel().getRecipeManager().byKey(Radiocraft.id("manpack_radio_upgrade")).isPresent(),
				"the recipe is not loaded (its mod_loaded condition)");
	}

	static void switchedOff(GameTestHelper helper) {
		boolean saved = RadiocraftServerConfig.INTEGRATION_TRAVELERS_BACKPACK.get();
		try {
			ServerPlayer player = wearing(helper, ManpackState.fresh(ManpackState.CAPACITY));
			RadiocraftServerConfig.INTEGRATION_TRAVELERS_BACKPACK.set(false);
			helper.assertTrue(ManpackRadio.find(player).isEmpty(), "switched off, the backpack is still a manpack");
			ItemStack manpack = new ItemStack(RadiocraftItems.HF_MANPACK.get());
			helper.assertFalse(new ManpackUpgradeRecipe(CraftingBookCategory.MISC).matches(
					CraftingInput.of(2, 1, List.of(manpack, new ItemStack(ModItems.BLANK_UPGRADE.get()))), helper.getLevel()), "switched off, it still crafts");
		}
		finally {
			RadiocraftServerConfig.INTEGRATION_TRAVELERS_BACKPACK.set(saved);
		}
	}
}
