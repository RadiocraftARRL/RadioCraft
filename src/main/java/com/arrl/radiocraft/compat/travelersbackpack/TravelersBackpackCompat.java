package com.arrl.radiocraft.compat.travelersbackpack;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;

/**
 * Traveler's Backpack support, safe to call whether or not it is installed: with it, RadioCraft adds a Manpack Radio
 * Upgrade (an HF Manpack and its Blank Upgrade) that makes any of its backpacks, worn, work as the HF manpack and still
 * hold everything a backpack does (maintainer, 2026-11-29). Nothing here touches its classes; {@link TbManpack} does,
 * and is only loaded when it is installed.
 */
public final class TravelersBackpackCompat {

	public static final String MOD_ID = "travelersbackpack";

	private TravelersBackpackCompat() {
	}

	public static boolean isLoaded() {
		return ModList.get().isLoaded(MOD_ID);
	}

	/** Installed and switched on in the server config: the upgrade works as a manpack and can be crafted. */
	public static boolean active() {
		return isLoaded() && com.arrl.radiocraft.compat.Integrations.on(com.arrl.radiocraft.RadiocraftServerConfig.INTEGRATION_TRAVELERS_BACKPACK);
	}

	/** Registers the upgrade on {@code modBus}, if Traveler's Backpack is installed. Call once, from the mod's constructor. */
	public static void register(IEventBus modBus) {
		if(isLoaded())
			TbManpack.register(modBus);
	}

	/**
	 * The Manpack Radio Upgrade in the backpack {@code player} wears, empty if none. A copy: change it through
	 * {@link #save}, so the backpack keeps it and sends it to the client.
	 */
	public static ItemStack wornManpack(Player player) {
		return active() ? TbManpack.find(player) : ItemStack.EMPTY;
	}

	/** Writes {@code stack} back as the upgrade in the backpack {@code player} wears. True if it was there to replace. */
	public static boolean save(Player player, ItemStack stack) {
		return active() && TbManpack.save(player, stack);
	}

	/** True if {@code stack} is the Manpack Radio Upgrade. */
	public static boolean isUpgrade(ItemStack stack) {
		return isLoaded() && TbManpack.isUpgrade(stack);
	}
}
