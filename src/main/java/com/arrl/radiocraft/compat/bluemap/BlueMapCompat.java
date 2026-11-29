package com.arrl.radiocraft.compat.bluemap;

import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.compat.Integrations;
import net.neoforged.fml.ModList;

/**
 * BlueMap (2026-11-29): RadioCraft's repeaters and its satellites' footprints on the server's web map, as marker sets
 * players can switch on and off there, kept up to date every half minute. Safe to call without BlueMap;
 * {@link BlueMapMarkers} touches its API. Switched off in the server config (Integrations), the sets are taken off.
 */
public final class BlueMapCompat {

	public static final String MOD_ID = "bluemap";

	private BlueMapCompat() {
	}

	public static boolean isLoaded() {
		return ModList.get().isLoaded(MOD_ID);
	}

	public static boolean active() {
		return isLoaded() && Integrations.on(RadiocraftServerConfig.INTEGRATION_BLUEMAP);
	}

	/** Starts keeping the markers, if BlueMap is installed. Call once, at common setup. */
	public static void register() {
		if(isLoaded())
			BlueMapMarkers.register();
	}

	/** How many repeater markers {@code level} would get on the map now (for tests); 0 without BlueMap. */
	public static int repeaterMarkers(net.minecraft.server.level.ServerLevel level) {
		return isLoaded() ? BlueMapMarkers.repeaterCount(level) : 0;
	}

	/** {@code text} escaped for the map's HTML (for tests). */
	public static String html(String text) {
		return BlueMapMarkers.html(text);
	}
}
