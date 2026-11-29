package com.arrl.radiocraft.common.logbook;

import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.common.advancements.ContactBook;
import com.arrl.radiocraft.common.computer.Logbook;
import com.arrl.radiocraft.common.computer.apps.LogbookHandler;
import com.arrl.radiocraft.common.init.RadiocraftItems;
import com.arrl.radiocraft.common.radio.Callsigns;
import com.arrl.radiocraft.common.radio.ft8.Ft8;
import com.arrl.radiocraft.common.radio.weather.WeatherReports;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Locale;
import java.util.UUID;

/**
 * The log that fills itself in (2026-11-21, maintainer: on by default, a server config to turn it off): every verified
 * two-way contact ({@link ContactBook}: each side heard the other within 5 minutes) goes in both players' own logs
 * ({@link PlayerLogs}): the other's call, the frequency and mode as heard, the signal reports both ways from how strong
 * each heard the other, where the other station was (grid square, dimension, biome, distance to 100 blocks, never
 * coordinates) and the VOTA villages both were in. A QSO is found verified again every few seconds while it goes on,
 * and FT8 logs its own: {@link Logbook#log} keeps it one line. A player carrying a Logbook hears the page turn.
 * <p>
 * Villages on the Air counts the contact whether or not the log is on ({@link Vota#contact}).
 */
public final class AutoLog {

	private AutoLog() {}

	public static boolean enabled() {
		return RadiocraftServerConfig.AUTO_LOG.get();
	}

	/** A verified contact was made (server thread, from {@code ContactTracker}). */
	public static void contact(MinecraftServer server, ContactBook.Contact contact) {
		ContactBook.Heard byA = contact.later(), byB = contact.earlier(); // A heard B (now), and B heard A.
		String refA = ref(server, byA), refB = ref(server, byB);
		long now = System.currentTimeMillis();
		ServerLevel overworld = server.overworld();
		String game = WeatherReports.timestamp(overworld.getDayTime());
		if(Vota.enabled())
			Vota.of(server).contact(server, contact.a(), refA, contact.b(), refB, overworld.getDayTime() / 24000L);
		if(!enabled())
			return;
		log(server, contact.a(), entry(server, now, game, byA, byB, refA, refB));
		log(server, contact.b(), entry(server, now, game, byB, byA, refB, refA));
	}

	/**
	 * The line {@code mine.hearer()} logs: {@code mine} is them hearing the other station, {@code theirs} the other
	 * station hearing them.
	 */
	static Logbook.Entry entry(MinecraftServer server, long utc, String game, ContactBook.Heard mine, ContactBook.Heard theirs, String myRef, String theirRef) {
		String mode = mine.mode().isEmpty() ? com.arrl.radiocraft.common.advancements.ContactTracker.usualMode(mine.hz()) : mine.mode();
		boolean ft8 = mode.equals("FT8"); // FT8 logs its own reports, in dB.
		return new Logbook.Entry(utc, game, call(server, mine.talker()), mine.hz() / 1_000_000.0D, mode, ft8 ? "" : report(mine.strength(), mode),
				ft8 ? "" : report(theirs.strength(), mode), "", where(server, theirs, mine), Logbook.VERIFIED, myRef, theirRef);
	}

	/** The signal report for a signal {@code strength} strong (0..1): "59", "599" on CW, a plain 59 if not known. */
	public static String report(float strength, String mode) {
		boolean cw = mode.equals("CW");
		if(Float.isNaN(strength))
			return cw ? "599" : "59";
		return Logbook.rst(strength, 0.1D, cw);
	}

	/** Where the other station ({@code theirs} is it hearing) was, seen from {@code mine}'s station: coarse only. */
	static Logbook.Where where(MinecraftServer server, ContactBook.Heard theirs, ContactBook.Heard mine) {
		String grid = Ft8.grid(theirs.x(), theirs.z());
		ServerLevel level = LogbookHandler.levelOf(server, theirs.dimension());
		String biome = level == null ? "" : LogbookHandler.biomeAtGrid(level, grid);
		int distance = theirs.dimension().equals(mine.dimension()) ? (int)Math.hypot(theirs.x() - mine.x(), theirs.z() - mine.z()) : -1;
		return new Logbook.Where(grid, theirs.dimension(), biome, distance);
	}

	/** The VOTA village the station that heard {@code heard} was in, or "". */
	static String ref(MinecraftServer server, ContactBook.Heard heard) {
		if(!Vota.enabled())
			return "";
		ServerLevel level = LogbookHandler.levelOf(server, heard.dimension());
		return level == null ? "" : Vota.refAt(level, new BlockPos(heard.x(), heard.y(), heard.z()));
	}

	/** A player's callsign, else their name in capitals, else a short id. */
	public static String call(MinecraftServer server, UUID player) {
		String call = Callsigns.playerCallsign(server, player);
		if(call != null && !call.isBlank())
			return call;
		ServerPlayer online = server.getPlayerList().getPlayer(player);
		if(online != null)
			return online.getGameProfile().getName().toUpperCase(Locale.ROOT);
		if(server.getProfileCache() != null) {
			String name = server.getProfileCache().get(player).map(com.mojang.authlib.GameProfile::getName).orElse("");
			if(!name.isEmpty())
				return name.toUpperCase(Locale.ROOT);
		}
		return player.toString().substring(0, 8).toUpperCase(Locale.ROOT);
	}

	/** Logs {@code entry} for {@code player}; a player online with a Logbook on them hears it go in. */
	public static Logbook.Logged log(MinecraftServer server, UUID player, Logbook.Entry entry) {
		ServerPlayer online = server.getPlayerList().getPlayer(player);
		Logbook.Logged done = PlayerLogs.of(server, player).log(entry, true);
		if(done == Logbook.Logged.ADDED) // And into their club's shared log (Open Parties and Claims, 2026-11-29).
			com.arrl.radiocraft.common.club.Clubs.alsoLog(server, player, call(server, player), entry);
		if(done == Logbook.Logged.ADDED && online != null && online.getInventory().hasAnyMatching(stack -> stack.is(RadiocraftItems.LOGBOOK.get()))) {
			online.displayClientMessage(Component.translatable("message.radiocraft.logbook.logged", entry.call(), entry.band().isEmpty()
					? com.arrl.radiocraft.common.computer.FrequencyList.mhz(entry.frequencyMhz()) : entry.band(), entry.mode()), true);
			online.serverLevel().playSound(null, online.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.5F, 1.2F);
		}
		if(done == Logbook.Logged.FULL && online != null && warnFull(player, online.serverLevel().getGameTime()))
			online.displayClientMessage(Component.translatable("message.radiocraft.logbook.full", Logbook.PLAYER_MAX_ENTRIES), false);
		return done;
	}

	/** When each player was last told their log is full (2026-11-21): once in 10 minutes, not at every contact. */
	private static final java.util.Map<UUID, Long> WARNED_FULL = new java.util.concurrent.ConcurrentHashMap<>();

	private static boolean warnFull(UUID player, long now) {
		Long last = WARNED_FULL.get(player);
		if(last != null && now - last < 12_000L && now >= last)
			return false;
		WARNED_FULL.put(player, now);
		return true;
	}
}
