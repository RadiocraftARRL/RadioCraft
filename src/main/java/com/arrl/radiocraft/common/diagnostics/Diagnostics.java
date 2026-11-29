package com.arrl.radiocraft.common.diagnostics;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.api.weather.WeatherSources;
import com.arrl.radiocraft.common.network.clientbound.CDiagnosticsPacket;
import com.arrl.radiocraft.common.perf.RcPerf;
import com.arrl.radiocraft.common.radio.Band;
import com.arrl.radiocraft.common.radio.antenna.networks.AntennaNetworkManager;
import com.arrl.radiocraft.common.radio.terrain.Clutter;
import com.arrl.radiocraft.common.radio.voice.RadiocraftVoicePlugin;
import com.arrl.radiocraft.compat.Integrations;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * RadioCraft Diagnostics, the server's half (2026-11-29): plain checks that RadioCraft's parts work on this server, a
 * ten second benchmark (server tick time and RadioCraft's share of it, one radio path's sums timed), and an op's upload
 * of the server log. The client's {@code DiagnosticsScreen} shows them, adds its own, and builds the report players
 * share. Server thread.
 */
@EventBusSubscriber(modid = Radiocraft.MOD_ID)
public final class Diagnostics {

	public static final String OK = "ok", WARN = "warn", FAIL = "fail", INFO = "info";
	public static final int BENCHMARK_TICKS = 200;
	/** A server tick past this is lag (a tick has 50 ms). */
	public static final double LAG_MS = 50.0D;

	/** A mod RadioCraft works with: its id, the name players know, and its switch (null if it has none). */
	private record Integration(String modId, String name, ModConfigSpec.ConfigValue<Boolean> toggle) {}

	private static final List<Integration> INTEGRATIONS = List.of(
			new Integration("curios", "Curios", RadiocraftServerConfig.INTEGRATION_CURIOS),
			new Integration("create", "Create", RadiocraftServerConfig.INTEGRATION_CREATE),
			new Integration("sable", "Sable", RadiocraftServerConfig.INTEGRATION_SABLE),
			new Integration("anotherweathermod", "Another Weather Mod", RadiocraftServerConfig.INTEGRATION_ANOTHER_WEATHER_MOD),
			new Integration("travelersbackpack", "Traveler's Backpack", RadiocraftServerConfig.INTEGRATION_TRAVELERS_BACKPACK),
			new Integration("sophisticatedbackpacks", "Sophisticated Backpacks", RadiocraftServerConfig.INTEGRATION_SOPHISTICATED_BACKPACKS),
			new Integration("emi", "EMI", RadiocraftServerConfig.INTEGRATION_EMI),
			new Integration("bluemap", "BlueMap", RadiocraftServerConfig.INTEGRATION_BLUEMAP),
			new Integration("openpartiesandclaims", "Open Parties and Claims", RadiocraftServerConfig.INTEGRATION_OPEN_PARTIES_AND_CLAIMS),
			new Integration("lootr", "Lootr", RadiocraftServerConfig.INTEGRATION_LOOTR),
			new Integration("computercraft", "CC: Tweaked", RadiocraftServerConfig.INTEGRATION_CC_TWEAKED),
			new Integration("sound_physics_remastered", "Sound Physics Remastered", null),
			new Integration("patchouli", "Patchouli (the Handbook)", null),
			new Integration("jei", "JEI", null),
			new Integration("jade", "Jade", null),
			new Integration("theoneprobe", "The One Probe", null));

	private static final class Bench {
		final ServerPlayer player;
		int ticksLeft = BENCHMARK_TICKS;
		final List<Long> tickNanos = new ArrayList<>();

		Bench(ServerPlayer player) {
			this.player = player;
		}
	}

	private static final Map<UUID, Bench> BENCHES = new HashMap<>();

	private Diagnostics() {
	}

	private static CompoundTag check(String status, String name, String detail) {
		CompoundTag tag = new CompoundTag();
		tag.putString("s", status);
		tag.putString("n", name);
		tag.putString("d", detail);
		return tag;
	}

	/** True if {@code player} may see and upload the server's log: an op, or the host of a single player world. */
	public static boolean isAdmin(ServerPlayer player) {
		return player.hasPermissions(2) || player.server.isSingleplayerOwner(player.getGameProfile());
	}

	/** The server's checks for {@code player}, sent to their screen. */
	public static void sendChecks(ServerPlayer player) {
		CompoundTag out = new CompoundTag();
		out.putString("kind", "checks");
		out.putBoolean("admin", isAdmin(player));
		out.put("checks", checks(player));
		out.putString("mods", modList());
		out.putString("version", modVersion());
		out.putBoolean("dedicated", player.server.isDedicatedServer());
		CDiagnosticsPacket.send(player, out);
	}

	public static ListTag checks(ServerPlayer player) {
		MinecraftServer server = player.server;
		ListTag list = new ListTag();

		double mspt = server.getAverageTickTimeNanos() / 1.0e6D;
		list.add(check(mspt > LAG_MS ? WARN : OK, "Server speed", String.format(Locale.ROOT, "%.1f ms per tick (%.1f ticks a second; 50 ms is the most a tick may take)",
				mspt, Math.min(20.0D, 1000.0D / Math.max(mspt, 1.0e-3D)))));

		if(RadiocraftVoicePlugin.API == null)
			list.add(check(FAIL, "Voice chat (server)", "Simple Voice Chat's server has not started: radios carry no voice. Check the server log for its error."));
		else {
			list.add(check(OK, "Voice chat (server)", "Simple Voice Chat is running"));
			VoicechatConnection connection = RadiocraftVoicePlugin.API.getConnectionOf(player.getUUID());
			Long mic = RadiocraftVoicePlugin.LAST_MIC.get(player.getUUID());
			String lastMic = mic == null ? "no microphone audio from you yet" : "your microphone was last heard " + (System.currentTimeMillis() - mic) / 1000 + " s ago";
			if(connection == null || !connection.isInstalled())
				list.add(check(FAIL, "Your voice chat", "Simple Voice Chat is not installed in your game, or did not connect: you cannot talk on radios"));
			else if(connection.isDisabled())
				list.add(check(WARN, "Your voice chat", "You switched voice chat off (its menu, default V): you cannot talk or hear radios"));
			else if(!connection.isConnected())
				list.add(check(FAIL, "Your voice chat", "Not connected to the voice server. On a server its UDP port (default 24454) must be open"));
			else
				list.add(check(OK, "Your voice chat", "Connected; " + lastMic));
		}

		int antennas = AntennaNetworkManager.getAllAntennas().size();
		list.add(check(INFO, "Radio networks", antennas + " antennas loaded in this world"));

		int bands = Band.getRegistered().size();
		long broken = Band.getRegistered().stream().filter(b -> b.losRange() <= 0).count();
		list.add(check(bands == 0 ? FAIL : broken > 0 ? WARN : OK, "Bands", bands + " bands configured" + (broken > 0 ? ", " + broken + " with no line of sight range (radios on them reach nobody nearby)" : "")));

		long recipes = server.getRecipeManager().getRecipes().stream().filter(r -> r.id().getNamespace().equals(Radiocraft.MOD_ID)).count();
		list.add(check(recipes < 50 ? FAIL : OK, "Recipes", recipes + " RadioCraft recipes loaded" + (recipes < 50 ? ": a datapack or mod has removed them" : "")));

		ServerLevel level = player.serverLevel();
		list.add(check(INFO, "Weather", "Weather comes from " + WeatherSources.get(level).name()));

		try {
			double db = Clutter.endDb(level, player.blockPosition(), player.blockPosition().east(500), 0.05D, 146.0e6D);
			list.add(check(Double.isFinite(db) ? OK : FAIL, "Signal through blocks", Double.isFinite(db)
					? String.format(Locale.ROOT, "works (%.1f dB lost through the blocks around you, looking east)", db) : "gave no number: something is wrong"));
		}
		catch(RuntimeException e) {
			list.add(check(FAIL, "Signal through blocks", "failed: " + e));
		}

		for(Integration mod : INTEGRATIONS) {
			if(!ModList.get().isLoaded(mod.modId()))
				continue;
			boolean on = mod.toggle() == null || Integrations.on(mod.toggle());
			list.add(check(on ? OK : WARN, "With " + mod.name(), on ? "installed, RadioCraft works with it" : "installed, but switched off in the server config (Integrations)"));
		}

		int errors = RadiocraftErrorLog.errors(), warnings = RadiocraftErrorLog.warnings();
		list.add(check(errors > 0 ? FAIL : warnings > 0 ? WARN : OK, "Errors", errors + " errors and " + warnings + " warnings about RadioCraft in the log since the "
				+ (server.isDedicatedServer() ? "server" : "game") + " started" + (errors + warnings > 0 ? " (in the report)" : "")));
		return list;
	}

	/** Every mod on this side, "id version", one per line. */
	public static String modList() {
		List<String> mods = new ArrayList<>();
		ModList.get().getMods().forEach(info -> mods.add(info.getModId() + " " + info.getVersion()));
		mods.sort(String::compareTo);
		return String.join("\n", mods);
	}

	public static String modVersion() {
		return ModList.get().getModContainerById(Radiocraft.MOD_ID).map(c -> c.getModInfo().getVersion().toString()).orElse("?");
	}

	// -------------------- BENCHMARK --------------------

	/** Starts {@code player}'s ten second benchmark: the answer comes as a packet when it is done. */
	public static void startBenchmark(ServerPlayer player) {
		if(!RcPerf.isRecording())
			RcPerf.start(player.server, BENCHMARK_TICKS / 20);
		BENCHES.put(player.getUUID(), new Bench(player));
	}

	/** True while {@code player}'s benchmark runs (for tests). */
	public static boolean benchmarking(UUID player) {
		return BENCHES.containsKey(player);
	}

	@SubscribeEvent
	public static void onServerTick(ServerTickEvent.Post event) {
		if(BENCHES.isEmpty())
			return;
		MinecraftServer server = event.getServer();
		long[] times = server.getTickTimesNanos();
		long last = times[(server.getTickCount() + times.length - 1) % times.length];
		var it = BENCHES.values().iterator();
		while(it.hasNext()) {
			Bench bench = it.next();
			bench.tickNanos.add(last);
			if(bench.player.hasDisconnected()) {
				it.remove();
				continue;
			}
			if(--bench.ticksLeft <= 0) {
				it.remove();
				finish(bench);
			}
		}
	}

	private static void finish(Bench bench) {
		CompoundTag out = new CompoundTag();
		out.putString("kind", "benchmark");
		double sum = 0.0D, worst = 0.0D;
		for(long nanos : bench.tickNanos) {
			sum += nanos / 1.0e6D;
			worst = Math.max(worst, nanos / 1.0e6D);
		}
		out.putDouble("msptMean", sum / Math.max(1, bench.tickNanos.size()));
		out.putDouble("msptWorst", worst);
		out.putDouble("radiocraftMs", RcPerf.radiocraftMsPerTick());
		ListTag top = new ListTag();
		for(String system : RcPerf.topSystems(5))
			top.add(StringTag.valueOf(system));
		out.put("radiocraftTop", top);
		timePipeline(bench.player, out);
		CDiagnosticsPacket.send(bench.player, out);
	}

	/** Times the sums one radio path does: the signal through the blocks round a station, and encoding a voice frame. */
	private static void timePipeline(ServerPlayer player, CompoundTag out) {
		ServerLevel level = player.serverLevel();
		BlockPos at = player.blockPosition();
		int rays = 32;
		long start = System.nanoTime();
		for(int i = 0; i < rays; i++) {
			double angle = i * Math.PI * 2.0D / rays;
			Clutter.endDb(level, at, at.offset((int)(Math.cos(angle) * 500), 0, (int)(Math.sin(angle) * 500)), 0.05D, 146.0e6D);
		}
		out.putDouble("rfMicros", (System.nanoTime() - start) / 1000.0D / rays);
		if(RadiocraftVoicePlugin.API != null) {
			OpusEncoder encoder = RadiocraftVoicePlugin.API.createEncoder();
			try {
				short[] frame = new short[960];
				for(int i = 0; i < frame.length; i++)
					frame[i] = (short)(Math.sin(i * 0.12D) * 8000);
				int frames = 25;
				start = System.nanoTime();
				for(int i = 0; i < frames; i++)
					encoder.encode(frame);
				out.putDouble("opusMicros", (System.nanoTime() - start) / 1000.0D / frames);
			}
			finally {
				encoder.close();
			}
		}
	}

	// -------------------- SERVER LOG --------------------

	/** Uploads the server's log for an admin; the URL (or why not) goes back to their screen. */
	public static void uploadServerLog(ServerPlayer player) {
		CompoundTag out = new CompoundTag();
		out.putString("kind", "serverLog");
		if(!isAdmin(player)) {
			out.putString("error", "only an op can upload the server's log");
			CDiagnosticsPacket.send(player, out);
			return;
		}
		String text = "RadioCraft " + modVersion() + " server log, uploaded by " + player.getGameProfile().getName() + " from Diagnostics\n\n"
				+ "===== RadioCraft warnings and errors =====\n" + String.join("\n", RadiocraftErrorLog.lines()) + "\n\n"
				+ "===== Mods on the server =====\n" + modList() + "\n\n"
				+ "===== latest.log =====\n" + McLogs.tail(FMLPaths.GAMEDIR.get().resolve("logs/latest.log"), McLogs.MAX_LOG_LINES);
		MinecraftServer server = player.server;
		McLogs.upload(text).whenComplete((url, error) -> server.execute(() -> {
			if(error != null)
				out.putString("error", String.valueOf(error.getCause() != null ? error.getCause().getMessage() : error.getMessage()));
			else
				out.putString("url", url);
			if(!player.hasDisconnected())
				CDiagnosticsPacket.send(player, out);
		}));
	}
}
