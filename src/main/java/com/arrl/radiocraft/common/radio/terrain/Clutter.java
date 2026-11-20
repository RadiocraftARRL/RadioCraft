package com.arrl.radiocraft.common.radio.terrain;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.api.antenna.IAntenna;
import com.arrl.radiocraft.common.perf.RcPerf;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * The blocks round each station (2026-11-20, see {@link RfMaterial} and {@link MaterialMath}): a profile of rays from
 * every antenna that takes part in a transmission, through the real blocks for {@code terrain_material_range} blocks,
 * worked out on the server thread and read on Simple Voice Chat's. A handheld's is worked out again when it moves to
 * another block, a fixed station's every {@link #FIXED_SECONDS}; one nobody has used for {@link #FORGET_SECONDS} is
 * dropped. Until an antenna has one its end of a path falls back on the flat indoor loss.
 * <p>
 * The voice thread asks, the server thread answers: an antenna without a profile, or with one from somewhere it has since
 * left, is put on a list the next server tick works through, {@code terrain_material_profiles_per_tick} at a time. On
 * the server thread itself (GameTests, data packets) a missing profile is worked out at once.
 */
@EventBusSubscriber(modid = Radiocraft.MOD_ID)
public final class Clutter {

	/** How long a fixed station's profile lasts before the blocks round it are looked at again. */
	static final double FIXED_SECONDS = 30.0D;
	/** A moving station's profile is not worked out again more often than this. */
	static final double MOVING_SECONDS = 0.5D;
	/** A handheld standing still has its blocks looked at again this often (someone may build round it). */
	static final double STANDING_SECONDS = 5.0D;
	/** Profiles nobody has asked for in this long are dropped. */
	static final double FORGET_SECONDS = 60.0D;
	/** Height of a station's antenna above its block, as {@link TerrainPropagation} has it. */
	public static final double ANTENNA_HEIGHT = 1.5D;

	/** One antenna's rays, and the ends of paths already worked out from them (by direction and band). */
	record Profile(ResourceKey<Level> dimension, long origin, long made, float[] soft, float[] metal, Map<Integer, Float> ends) {}

	private static final class Entry {
		volatile Profile profile;
		volatile long used = System.nanoTime();
	}

	private static final Map<IAntenna, Entry> ENTRIES = new ConcurrentHashMap<>();
	private static final Set<IAntenna> WANTED = ConcurrentHashMap.newKeySet();

	public static final LongAdder PROFILES_WORKED_OUT = new LongAdder();
	public static final LongAdder PROFILE_NANOS = new LongAdder();

	private Clutter() {}

	public static boolean enabled() {
		return TerrainPropagation.enabled() && RadiocraftServerConfig.TERRAIN_MATERIALS.get();
	}

	/** How far the rays look in {@code level}: further where there is no terrain map (a ceiling, the Nether). */
	public static int range(Level level) {
		return level.dimensionType().hasCeiling() ? RadiocraftServerConfig.TERRAIN_MATERIAL_RANGE_CEILING.get()
				: RadiocraftServerConfig.TERRAIN_MATERIAL_RANGE.get();
	}

	/**
	 * What the blocks round {@code antenna} at {@code at} cost a signal to or from {@code toward}, dB, on a band at
	 * {@code hz}: along the straight line, or for skip ({@code elevation} not NaN) leaving at that angle above the
	 * horizon towards it. NaN while the antenna has no profile yet (use the indoor loss instead). Any thread.
	 */
	public static double endDb(IAntenna antenna, Level level, BlockPos at, BlockPos toward, double elevation, double hz) {
		if(antenna == null || level == null)
			return Double.NaN;
		Profile profile = profile(antenna, level, at);
		if(profile == null)
			return Double.NaN;
		double dx = toward.getX() - at.getX(), dz = toward.getZ() - at.getZ(), dy;
		if(Double.isNaN(elevation))
			dy = toward.getY() - at.getY();
		else
			dy = Math.tan(elevation) * Math.sqrt(dx * dx + dz * dz);
		double scale = MaterialMath.bandScale(hz);
		int key = key(dx, dy, dz, scale);
		Float known = profile.ends().get(key);
		if(known != null)
			return known;
		float db = (float)MaterialMath.endLossDb(profile.soft(), profile.metal(), dx, dy, dz, scale,
				RadiocraftServerConfig.TERRAIN_BEND_DB.get(), RadiocraftServerConfig.TERRAIN_MATERIAL_MAX_DB.get());
		if(profile.ends().size() < 4096)
			profile.ends().put(key, db);
		return db;
	}

	/**
	 * As {@link #endDb(IAntenna, Level, BlockPos, BlockPos, double, double)} for a station at {@code at} that has no
	 * antenna, from a profile made now and not kept (/rcdebug, GameTests). Server thread.
	 */
	public static double endDb(ServerLevel level, BlockPos at, BlockPos toward, double elevation, double hz) {
		Profile profile = make(level, at);
		double dx = toward.getX() - at.getX(), dz = toward.getZ() - at.getZ();
		double dy = Double.isNaN(elevation) ? toward.getY() - at.getY() : Math.tan(elevation) * Math.sqrt(dx * dx + dz * dz);
		return MaterialMath.endLossDb(profile.soft(), profile.metal(), dx, dy, dz, MaterialMath.bandScale(hz),
				RadiocraftServerConfig.TERRAIN_BEND_DB.get(), RadiocraftServerConfig.TERRAIN_MATERIAL_MAX_DB.get());
	}

	/** A direction to 5 degrees and a band's scale to a hundredth, as one number. */
	private static int key(double dx, double dy, double dz, double scale) {
		int az = Math.floorMod((int)Math.round(Math.toDegrees(Math.atan2(dx, dz)) / 5.0D), 72);
		int el = (int)Math.round(Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))) / 5.0D) + 18;
		return ((int)Math.round(scale * 100.0D) * 37 + el) * 72 + az;
	}

	/** The antenna's profile if it is good for {@code at}, asking for a new one if not; null if there is none yet. */
	private static Profile profile(IAntenna antenna, Level level, BlockPos at) {
		Entry entry = ENTRIES.computeIfAbsent(antenna, k -> new Entry());
		long now = System.nanoTime();
		entry.used = now;
		Profile profile = entry.profile;
		// Where it was made: good for a while (the blocks round it may change); elsewhere: good until it may be redone.
		boolean good = profile != null && profile.dimension() == level.dimension() && now - profile.made() < seconds(
				profile.origin() != at.asLong() ? MOVING_SECONDS : antenna.getPlayer() != null ? STANDING_SECONDS : FIXED_SECONDS);
		if(good)
			return profile;
		if(level instanceof ServerLevel server && server.getServer().isSameThread()) {
			entry.profile = profile = make(server, at);
			return profile;
		}
		WANTED.add(antenna);
		return profile != null && profile.dimension() == level.dimension() ? profile : null;
	}

	private static long seconds(double s) {
		return (long)(s * 1e9D);
	}

	/** Works out a profile from a station at {@code at}. Server thread. */
	static Profile make(ServerLevel level, BlockPos at) {
		long start = System.nanoTime();
		float[][] rays = MaterialMath.profile(blocks(level), at.getX() + 0.5D, at.getY() + ANTENNA_HEIGHT, at.getZ() + 0.5D, range(level));
		long end = System.nanoTime();
		PROFILES_WORKED_OUT.increment();
		PROFILE_NANOS.add(end - start);
		return new Profile(level.dimension(), at.asLong(), end, rays[0], rays[1], new ConcurrentHashMap<>());
	}

	/**
	 * The loss along a straight line between two points, dB, on a band at {@code hz} (the leaky feeder's coupling):
	 * the block at {@code ignore} (the cable itself) does not count. Server thread.
	 */
	public static double lineDb(ServerLevel level, Vec3 from, Vec3 to, double hz, BlockPos ignore) {
		Vec3 d = to.subtract(from);
		double length = d.length();
		if(length <= 0.0D)
			return 0.0D;
		double[] out = new double[2];
		MaterialMath.march(blocks(level), from.x, from.y, from.z, d.x / length, d.y / length, d.z / length, length,
				ignore == null ? Long.MIN_VALUE : ignore.asLong(), out);
		return MaterialMath.lineDb(out[0], out[1], MaterialMath.bandScale(hz), RadiocraftServerConfig.TERRAIN_MATERIAL_MAX_DB.get());
	}

	/** The loaded blocks of a level, chunk by chunk without loading any; null for the rest and outside the build height. */
	static MaterialMath.Blocks blocks(ServerLevel level) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int min = level.getMinBuildHeight(), max = level.getMaxBuildHeight();
		return new MaterialMath.Blocks() {
			private long chunkKey = Long.MIN_VALUE;
			private LevelChunk chunk;

			@Override
			public double at(int x, int y, int z) {
				if(y < min || y >= max)
					return y < min ? Double.NaN : 0.0D; // Open sky above the build height, nothing below the bottom.
				long key = ((long)(x >> 4) << 32) ^ ((z >> 4) & 0xFFFFFFFFL);
				if(key != chunkKey) {
					chunkKey = key;
					chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
				}
				if(chunk == null)
					return Double.NaN;
				RfMaterial.Of block = RfMaterial.of(chunk.getBlockState(pos.set(x, y, z)));
				return block.material() == RfMaterial.METAL ? -block.db() : block.db();
			}
		};
	}

	/** Profiles kept, for /rcdebug. */
	public static int size() {
		return ENTRIES.size();
	}

	public static void clear() {
		ENTRIES.clear();
		WANTED.clear();
	}

	@SubscribeEvent
	public static void onServerTick(ServerTickEvent.Post event) {
		if(ENTRIES.isEmpty() && WANTED.isEmpty())
			return;
		long perf = RcPerf.begin();
		int budget = RadiocraftServerConfig.TERRAIN_MATERIAL_PROFILES_PER_TICK.get();
		Iterator<IAntenna> wanted = WANTED.iterator();
		while(budget > 0 && wanted.hasNext()) {
			IAntenna antenna = wanted.next();
			wanted.remove();
			IAntenna.AntennaPos pos = antenna.getAntennaPos();
			Entry entry = ENTRIES.get(antenna);
			if(entry == null || pos == null || !(pos.level() instanceof ServerLevel level))
				continue;
			entry.profile = make(level, pos.world());
			budget--;
		}
		if(event.getServer().getTickCount() % 100 == 0) {
			long now = System.nanoTime();
			ENTRIES.values().removeIf(e -> now - e.used > seconds(FORGET_SECONDS));
		}
		RcPerf.end("rf_materials", perf);
	}

	@SubscribeEvent
	public static void onTagsUpdated(TagsUpdatedEvent event) {
		RfMaterial.forget();
		clear();
	}

	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		clear();
		RfMaterial.forget();
	}
}
