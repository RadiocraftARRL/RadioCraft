package com.arrl.radiocraft.common.perf;

import com.arrl.radiocraft.Radiocraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * RadioCraft's own server tick time by system, for {@code /rcdebug perf} (1.14 step 1). Off unless a recording is
 * running, so it costs one boolean read per timed call otherwise. While recording, every RadioCraft block entity
 * ticker (timed by {@code mixin/MixinBoundTickingBlockEntity}, grouped by block entity type) and each tick handler
 * that calls {@link #begin}/{@link #end} adds its time to the current tick; at the end of each server tick the totals
 * roll into the window's sum and worst. Server thread only: anything timed from another thread is ignored.
 */
@EventBusSubscriber(modid = Radiocraft.MOD_ID)
public final class RcPerf {

	private static volatile boolean recording;
	private static Thread serverThread;
	private static int ticksLeft;
	private static int ticks;
	private static long startedAt;
	private static final Map<String, Acc> ACCS = new HashMap<>();
	private static String lastReport = "No recording yet: /rcdebug perf start [seconds]";
	private static final Map<BlockEntityType<?>, String> BE_KEYS = new IdentityHashMap<>();

	private RcPerf() {}

	private static final class Acc {
		long tickNanos; // This tick so far.
		int tickCalls;
		long sumNanos;
		long worstNanos;
		long calls;
	}

	/** Starts a recording of {@code seconds} worth of server ticks, dropping any running one. */
	public static synchronized void start(MinecraftServer server, int seconds) {
		ACCS.clear();
		ticks = 0;
		ticksLeft = Math.max(1, seconds) * 20;
		startedAt = System.currentTimeMillis();
		serverThread = server.getRunningThread();
		recording = true;
	}

	public static boolean isRecording() {
		return recording;
	}

	/** Start of a timed section: 0 when not recording (then {@link #end} does nothing). */
	public static long begin() {
		return recording ? System.nanoTime() : 0L;
	}

	/** Adds the time since {@code start} (from {@link #begin}) to {@code key}'s total for this tick. */
	public static void end(String key, long start) {
		if(start == 0L || !recording || Thread.currentThread() != serverThread)
			return;
		add(key, System.nanoTime() - start);
	}

	/** The report key for a block entity type: its id for RadioCraft's own types, null for every other mod's. */
	public static String keyFor(BlockEntityType<?> type) {
		String key = BE_KEYS.get(type);
		if(key == null && !BE_KEYS.containsKey(type)) {
			ResourceLocation id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
			key = id != null && id.getNamespace().equals(Radiocraft.MOD_ID) ? "be:" + id.getPath() : null;
			BE_KEYS.put(type, key);
		}
		return key;
	}

	/** True when a block entity tick should be timed: recording, and on the server thread. */
	public static boolean timesHere() {
		return recording && Thread.currentThread() == serverThread;
	}

	public static void add(String key, long nanos) {
		Acc acc = ACCS.computeIfAbsent(key, k -> new Acc());
		acc.tickNanos += nanos;
		acc.tickCalls++;
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onServerTick(ServerTickEvent.Post event) {
		if(!recording)
			return;
		ticks++;
		for(Acc acc : ACCS.values()) {
			acc.sumNanos += acc.tickNanos;
			acc.worstNanos = Math.max(acc.worstNanos, acc.tickNanos);
			acc.calls += acc.tickCalls;
			acc.tickNanos = 0L;
			acc.tickCalls = 0;
		}
		if(--ticksLeft <= 0) {
			recording = false;
			lastReport = report(event.getServer());
			Radiocraft.LOGGER.info("RadioCraft perf recording finished:\n{}", lastReport);
		}
	}

	/** RadioCraft's mean server time per tick in the last (or running) recording, ms; 0 with none. */
	public static synchronized double radiocraftMsPerTick() {
		if(ticks == 0)
			return 0.0D;
		long total = 0L;
		for(Acc acc : ACCS.values())
			total += acc.sumNanos;
		return total / 1.0e6D / ticks;
	}

	/** RadioCraft's {@code n} busiest systems in the last (or running) recording, as "name 0.123 ms". */
	public static synchronized List<String> topSystems(int n) {
		if(ticks == 0)
			return List.of();
		List<Map.Entry<String, Acc>> rows = new ArrayList<>(ACCS.entrySet());
		rows.sort((a, b) -> Long.compare(b.getValue().sumNanos, a.getValue().sumNanos));
		List<String> out = new ArrayList<>();
		for(Map.Entry<String, Acc> row : rows.subList(0, Math.min(n, rows.size())))
			out.add(String.format(Locale.ROOT, "%s %.3f ms", row.getKey(), row.getValue().sumNanos / 1.0e6D / ticks));
		return out;
	}

	/** The finished report, or the running one so far. */
	public static synchronized String currentReport(MinecraftServer server) {
		return recording ? "(still recording, " + ticksLeft / 20 + " s left)\n" + report(server) : lastReport;
	}

	private static String report(MinecraftServer server) {
		if(ticks == 0)
			return "Nothing recorded yet.";
		List<Map.Entry<String, Acc>> rows = new ArrayList<>(ACCS.entrySet());
		rows.sort((a, b) -> Long.compare(b.getValue().sumNanos, a.getValue().sumNanos));
		long total = 0L;
		for(Map.Entry<String, Acc> row : rows)
			total += row.getValue().sumNanos;
		StringBuilder sb = new StringBuilder();
		sb.append(String.format(Locale.ROOT, "%d ticks over %.0f s. Server mean tick (last 100): %.2f ms. RadioCraft: %.3f ms/tick%n",
				ticks, (System.currentTimeMillis() - startedAt) / 1000.0D, server.getAverageTickTimeNanos() / 1.0e6D, total / 1.0e6D / ticks));
		sb.append("system: mean ms/tick, worst ms, calls/tick\n");
		for(Map.Entry<String, Acc> row : rows) {
			Acc acc = row.getValue();
			sb.append(String.format(Locale.ROOT, "  %s: %.3f, %.2f, %.1f%n", row.getKey(),
					acc.sumNanos / 1.0e6D / ticks, acc.worstNanos / 1.0e6D, acc.calls / (double)ticks));
		}
		return sb.toString().stripTrailing();
	}
}
