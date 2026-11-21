package com.arrl.radiocraft.client.events;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.client.RadiocraftClientValues;
import com.arrl.radiocraft.client.blockentity.RadioBlockEntityClientHandler;
import com.arrl.radiocraft.client.render.AdsbScopes;
import com.arrl.radiocraft.client.screens.computer.ComputerSession;
import com.arrl.radiocraft.client.screens.moderation.ModerationDesk;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/**
 * Leaving a server or world (2026-11-21): a held push-to-talk is let go, so it can't key the mic on the next server,
 * and the client caches that hold the old level or framebuffers are emptied. The others clear themselves
 * (CrtMonitorPictures, CrtMonitorWaterfalls, SatelliteSkyRenderer, ComputerMusic).
 */
@EventBusSubscriber(modid = Radiocraft.MOD_ID, value = Dist.CLIENT)
public final class ClientLogout {

	private ClientLogout() {}

	@SubscribeEvent
	public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
		RadiocraftClientValues.reset();
		RadioBlockEntityClientHandler.clearAll();
		ComputerSession.clearAll();
		ModerationDesk.clearAll();
		AdsbScopes.clearAll();
	}
}
