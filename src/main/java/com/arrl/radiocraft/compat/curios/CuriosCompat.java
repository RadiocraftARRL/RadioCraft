package com.arrl.radiocraft.compat.curios;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.List;

/**
 * Curios support, safe to call whether or not Curios is installed: a VHF handheld (or a spare small battery) can be
 * worn in the belt slot. A worn handheld receives like one in the inventory, drains its battery, and talks with the
 * "talk on worn radio" key. Nothing here touches a Curios class; {@link CuriosIntegration} does, and only runs when
 * Curios is loaded. The slots themselves come from data: {@code data/radiocraft/curios/entities} gives players the belt,
 * back and body slots and {@code data/curios/tags/item/<slot>} lists what fits (the FCC badge goes on the body
 * slot and needs no code).
 */
public final class CuriosCompat {

    private static final boolean LOADED = ModList.get().isLoaded("curios");

    private CuriosCompat() {}

    public static boolean isLoaded() {
        return LOADED;
    }

    /** Installed and switched on in the server config: what RadioCraft finds worn in its slots. */
    public static boolean active() {
        return LOADED && com.arrl.radiocraft.compat.Integrations.on(com.arrl.radiocraft.RadiocraftServerConfig.INTEGRATION_CURIOS);
    }

    /** Lets the handheld be worn and tick there. Call once, at common setup. */
    public static void register() {
        if(LOADED)
            CuriosIntegration.register();
    }

    /** The HF manpacks a player wears on the back slot; empty without Curios. */
    public static List<ItemStack> wornManpacks(Player player) {
        return active() ? CuriosIntegration.wornManpacks(player) : List.of();
    }

    /** The CB portables a player wears on the back slot; empty without Curios. */
    public static List<ItemStack> wornCbPortables(Player player) {
        return active() ? CuriosIntegration.wornCbPortables(player) : List.of();
    }

    /** The FCC badges a player wears; empty without Curios. */
    public static List<ItemStack> wornFccBadges(Player player) {
        return active() ? CuriosIntegration.wornFccBadges(player) : List.of();
    }

    /** The VHF handhelds a player wears, in slot order; empty without Curios. */
    public static List<ItemStack> wornHandhelds(Player player) {
        return active() ? CuriosIntegration.wornHandhelds(player) : List.of();
    }
}
