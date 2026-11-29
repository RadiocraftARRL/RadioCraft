package com.arrl.radiocraft.compat.cctweaked;

import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.compat.Integrations;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;

/**
 * CC: Tweaked (2026-11-29): a computer beside (or wired to) a radio or a Headless APRS TNC can work it from Lua. A radio
 * is a {@code radiocraft_radio} peripheral (tune, power, squelch, the S-meter); a TNC is a {@code radiocraft_tnc}
 * (callsign, send APRS messages and beacons, and an {@code aprs_packet} event for each packet it decodes), so players
 * can build their own BBS, beacon or repeater controller. Safe to call without CC: Tweaked; {@link CcPeripherals}
 * touches its API. Switched off in the server config (Integrations), the blocks are no peripherals.
 */
public final class CcCompat {

	public static final String MOD_ID = "computercraft";

	private CcCompat() {
	}

	public static boolean isLoaded() {
		return ModList.get().isLoaded(MOD_ID);
	}

	/** Installed and switched on in the server config. */
	public static boolean active() {
		return isLoaded() && Integrations.on(RadiocraftServerConfig.INTEGRATION_CC_TWEAKED);
	}

	/** Registers the peripherals on {@code modBus}, if CC: Tweaked is installed. Call once, from the mod's constructor. */
	public static void register(IEventBus modBus) {
		if(isLoaded())
			modBus.addListener(CcPeripherals::registerCapabilities);
	}
}
