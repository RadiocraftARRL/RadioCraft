package com.arrl.radiocraft.compat.sophisticatedbackpacks;

import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.compat.Integrations;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;

/**
 * Sophisticated Backpacks support (2026-11-29), as for Traveler's Backpack: a Manpack Radio Upgrade (an HF Manpack and
 * its Upgrade Base) makes any of its backpacks, worn on the back, work as the HF manpack and still hold everything.
 * Safe to call without it; {@link SbManpack} touches its classes.
 */
public final class SophisticatedBackpacksCompat {

	public static final String MOD_ID = "sophisticatedbackpacks";

	private SophisticatedBackpacksCompat() {
	}

	public static boolean isLoaded() {
		return ModList.get().isLoaded(MOD_ID);
	}

	/** Installed and switched on in the server config. */
	public static boolean active() {
		return isLoaded() && Integrations.on(RadiocraftServerConfig.INTEGRATION_SOPHISTICATED_BACKPACKS);
	}

	/** Registers the upgrade on {@code modBus}, if it is installed. Call once, from the mod's constructor. */
	public static void register(IEventBus modBus) {
		if(isLoaded())
			SbManpack.register(modBus);
	}

	/** A copy of the Manpack Radio Upgrade in the backpack {@code player} wears, empty if none. */
	public static ItemStack wornManpack(Player player) {
		return active() ? SbManpack.find(player) : ItemStack.EMPTY;
	}

	public static boolean save(Player player, ItemStack stack) {
		return active() && SbManpack.save(player, stack);
	}

	public static boolean isUpgrade(ItemStack stack) {
		return isLoaded() && SbManpack.isUpgrade(stack);
	}
}
