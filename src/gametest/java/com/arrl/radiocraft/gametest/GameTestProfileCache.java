package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.Services;
import net.minecraft.server.players.GameProfileCache;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

import java.io.File;
import java.lang.reflect.Field;

/**
 * The GameTest server has no player profile cache, and Open Parties and Claims needs one as it starts (it crashes
 * otherwise, 2026-11-29). In a GameTest run with it installed, this gives the server one first, in the test run's own
 * folder. Test code only: never shipped.
 */
@EventBusSubscriber(modid = Radiocraft.MOD_ID)
public final class GameTestProfileCache {

	private GameTestProfileCache() {}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onServerAboutToStart(ServerAboutToStartEvent event) {
		MinecraftServer server = event.getServer();
		if(server.getProfileCache() != null || !net.neoforged.fml.ModList.get().isLoaded("openpartiesandclaims"))
			return;
		try {
			Field field = MinecraftServer.class.getDeclaredField("services");
			field.setAccessible(true);
			Services old = (Services)field.get(server);
			GameProfileCache cache = new GameProfileCache(old.profileRepository(), new File(server.getServerDirectory().toFile(), "gametest_usercache.json"));
			field.set(server, new Services(old.sessionService(), old.servicesKeySet(), old.profileRepository(), cache));
		}
		catch(ReflectiveOperationException | RuntimeException e) {
			Radiocraft.LOGGER.warn("Could not give the GameTest server a profile cache for Open Parties and Claims: {}", e.toString());
		}
	}
}
