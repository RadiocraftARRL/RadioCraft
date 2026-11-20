package com.arrl.radiocraft.common.radio.eggs;

import com.arrl.radiocraft.common.advancements.RadiocraftAdvancements;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The lid joke (2026-11-20; maintainer: transmitting SSB on 7.200 and 14.313 should get one): two frequencies famous in
 * ham lore for their manners. Keying up SSB within {@link #WINDOW_HZ} of either shows a line on the action bar (one of
 * {@link #LINES}, a minute apart at most) and earns the hidden Certified Lid advancement. About the frequencies'
 * reputation only, never anyone on them.
 */
public final class LidFrequencies {

	public static final float[] FREQUENCIES = { 7_200_000.0F, 14_313_000.0F };
	public static final float WINDOW_HZ = 2_000.0F;
	/** How many lines there are (radiocraft.lid.0 up to it). */
	public static final int LINES = 4;
	static final long QUIET_MILLIS = 60_000L;
	private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();

	private LidFrequencies() {}

	/** True within {@link #WINDOW_HZ} of 7.200 or 14.313 MHz. */
	public static boolean onOne(double hz) {
		for(float lid : FREQUENCIES)
			if(Math.abs(hz - lid) <= WINDOW_HZ)
				return true;
		return false;
	}

	/** {@code talker} is sending SSB on {@code hz} (any thread): the joke, at most a minute apart, on the server thread. */
	public static void keyed(MinecraftServer server, UUID talker, double hz) {
		if(server == null || talker == null || !onOne(hz))
			return;
		long now = System.currentTimeMillis();
		Long last = LAST.get(talker);
		if(last != null && now - last < QUIET_MILLIS)
			return;
		LAST.put(talker, now);
		server.execute(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(talker);
			if(player == null)
				return;
			int line = Math.floorMod(now / 1000L, LINES);
			player.displayClientMessage(Component.translatable("radiocraft.lid." + line, String.format(java.util.Locale.ROOT, "%.3f", hz / 1e6D)), true);
			RadiocraftAdvancements.grant(player, RadiocraftAdvancements.CERTIFIED_LID);
		});
	}

	/** Forgets who heard it when (tests). */
	public static void reset() {
		LAST.clear();
	}
}
