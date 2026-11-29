package com.arrl.radiocraft.compat.lootr;

import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.compat.Integrations;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * Lootr (2026-11-29): it gives each player their own copy of a loot chest's contents. RadioCraft's structures (ham
 * shacks, repeater sites, observatories...) fill ordinary chests from loot tables, so Lootr converts them by itself
 * with no code. Switched off in the server config (Integrations), RadioCraft puts its mod id on Lootr's loot mod
 * blacklist, so chests in newly generated RadioCraft structures stay ordinary chests (ones already converted stay
 * Lootr's). Safe to call without Lootr; {@link LootrIntegration} touches its API.
 */
public final class LootrCompat {

	public static final String MOD_ID = "lootr";

	private LootrCompat() {
	}

	public static boolean isLoaded() {
		return ModList.get().isLoaded(MOD_ID);
	}

	/** Keeps Lootr's blacklist in step with the switch: as a world starts and whenever the server config is reloaded. */
	public static void register(IEventBus modBus) {
		if(!isLoaded())
			return;
		NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> apply());
		modBus.addListener((ModConfigEvent.Loading event) -> apply());
		modBus.addListener((ModConfigEvent.Reloading event) -> apply());
	}

	/** Puts RadioCraft on Lootr's loot mod blacklist or takes it off, as the switch says. */
	public static void apply() {
		if(isLoaded() && RadiocraftServerConfig.SPEC.isLoaded())
			LootrIntegration.blacklistRadiocraft(!Integrations.on(RadiocraftServerConfig.INTEGRATION_LOOTR));
	}

	/** True if RadioCraft is on Lootr's loot mod blacklist now (false without Lootr). */
	public static boolean isBlacklisted() {
		return isLoaded() && LootrIntegration.isBlacklisted();
	}
}
