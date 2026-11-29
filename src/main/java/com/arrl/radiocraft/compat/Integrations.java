package com.arrl.radiocraft.compat;

import com.arrl.radiocraft.RadiocraftServerConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The server's switches for RadioCraft's integrations with other mods (the Integrations section of the server config,
 * maintainer 2026-11-29). An integration works only with its mod installed and its switch on. Before a world's config
 * is loaded (the title screen), every switch reads on; on a client the server's config is the one sent from the server.
 */
public final class Integrations {

	private Integrations() {
	}

	/** True if {@code toggle} is on (or no world config is loaded yet). */
	public static boolean on(ModConfigSpec.ConfigValue<Boolean> toggle) {
		return !RadiocraftServerConfig.SPEC.isLoaded() || toggle.get();
	}
}
