package com.arrl.radiocraft.compat;

import com.arrl.radiocraft.compat.sophisticatedbackpacks.SophisticatedBackpacksCompat;
import com.arrl.radiocraft.compat.travelersbackpack.TravelersBackpackCompat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * An HF Manpack built into a worn backpack from another mod (2026-11-29): Traveler's Backpack's or Sophisticated
 * Backpacks' manpack upgrade. Safe to call with neither installed. A manpack found here is a copy: change it through
 * {@link #save}, so the backpack keeps it and sends it to the client.
 */
public final class BackpackManpacks {

	private BackpackManpacks() {
	}

	/** The manpack upgrade in the backpack {@code player} wears, empty if none (or its integration is switched off). */
	public static ItemStack worn(Player player) {
		ItemStack found = TravelersBackpackCompat.wornManpack(player);
		return found.isEmpty() ? SophisticatedBackpacksCompat.wornManpack(player) : found;
	}

	/** True if {@code stack} is one of the backpack mods' manpack upgrades. */
	public static boolean isUpgrade(ItemStack stack) {
		return TravelersBackpackCompat.isUpgrade(stack) || SophisticatedBackpacksCompat.isUpgrade(stack);
	}

	/** Writes {@code stack}, a manpack upgrade, back into the backpack {@code player} wears. True if it was there. */
	public static boolean save(Player player, ItemStack stack) {
		if(TravelersBackpackCompat.isUpgrade(stack))
			return TravelersBackpackCompat.save(player, stack);
		return SophisticatedBackpacksCompat.isUpgrade(stack) && SophisticatedBackpacksCompat.save(player, stack);
	}
}
