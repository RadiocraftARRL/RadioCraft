package com.arrl.radiocraft.common.radio.feeder;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.api.antenna.IAntenna;
import com.arrl.radiocraft.api.benetworks.BENetworkObject;
import com.arrl.radiocraft.common.be_networks.WireUtils;
import com.arrl.radiocraft.common.be_networks.network_objects.AntennaNetworkObject;
import com.arrl.radiocraft.common.be_networks.network_objects.RadioNetworkObject;
import com.arrl.radiocraft.common.blockentities.radio.RadioBlockEntity;
import com.arrl.radiocraft.common.blocks.RadiatingCoaxBlock;
import com.arrl.radiocraft.common.blocks.Strand;
import com.arrl.radiocraft.common.perf.RcPerf;
import com.arrl.radiocraft.common.radio.Band;
import com.arrl.radiocraft.common.radio.antenna.AntennaVoicePacket;
import com.arrl.radiocraft.common.radio.antenna.StaticAntenna;
import com.arrl.radiocraft.common.radio.antenna.networks.AntennaNetworkManager;
import com.arrl.radiocraft.common.radio.voice.handheld.DockedHandheld;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The leaky feeder (radiating coax, 2026-11-20): handhelds near a run of it are coupled, on VHF, to what its coax leads
 * to.
 *
 * <p><b>Cost.</b> Nothing is added to the antenna networks, nothing ticks per block, and nothing at all happens while no
 * handheld is near radiating coax. Every {@link #EVERY_TICKS} ticks, on the server thread, each handheld on the VHF
 * network (in a player's hand or in a desk charger) looks in the {@link LeakyFeederIndex} for radiating coax within
 * {@link RadiocraftServerConfig#LEAKY_FEEDER_RANGE}, casts one ray to the nearest block of it, and gets a coupling
 * ({@link FeederMath#coupling}). The run of cable it found and the devices on its coax are worked out once and kept a
 * while. The result goes out as an immutable {@link Snapshot} that the voice thread only reads: one map lookup per
 * packet, which finds nothing almost everywhere.</p>
 *
 * <p><b>Signal paths.</b> The feeder never sends a packet of its own for a radio. It makes the path a packet already
 * takes stronger, so a talker is never heard twice:</p>
 * <ul>
 *     <li>A radio or repeater on the coax and a coupled handheld: what its antenna (or its bare connector, with no
 *     antenna) sends to the handheld, or hears from it, is at least as strong as the path along the cable
 *     ({@link #toward}, {@link #from}).</li>
 *     <li>Two handhelds coupled to the same run hear each other at least through the cable ({@link #between}).</li>
 *     <li>With no radio on the coax, only an antenna (passive): what the antenna hears from outside is passed down the
 *     cable to the coupled handhelds, and what they say goes out of the antenna, both with heavy extra loss
 *     ({@link #relay}).</li>
 * </ul>
 * VHF bands only: on HF radiating coax is just coax.
 */
@EventBusSubscriber(modid = Radiocraft.MOD_ID)
public final class LeakyFeeders {

	/** How often (ticks) handhelds are matched to the cable. */
	public static final int EVERY_TICKS = 10;
	/** How often (ticks) an active run looks again at what is on its coax. */
	public static final int RESOLVE_TICKS = 40;
	/** The most radiating coax one run is followed through. */
	public static final int MAX_RUN = 1024;

	/** A handheld coupled to a run: at {@code segment} (packed), with this share of signal crossing. */
	public record Coupled(Run run, long segment, double coupling) {}

	/** Something on a run's coax that sends and hears for a station: an antenna, or a radio's bare connector. */
	public record Endpoint(Run run, long pos, boolean passive) {}

	/** One connected stretch of radiating coax in a level. */
	public static final class Run {
		final ResourceKey<Level> level;
		final LongOpenHashSet segments;
		final long anchor;
		int version;
		long resolvedTick = Long.MIN_VALUE;
		Map<IAntenna, Endpoint> endpoints = Map.of();
		boolean passive;

		Run(ResourceKey<Level> level, LongOpenHashSet segments, long anchor, int version) {
			this.level = level;
			this.segments = segments;
			this.anchor = anchor;
			this.version = version;
		}

		public int length() {
			return segments.size();
		}

		public BlockPos anchor() {
			return BlockPos.of(anchor);
		}

		public boolean isPassive() {
			return passive;
		}

		public Map<IAntenna, Endpoint> endpoints() {
			return endpoints;
		}
	}

	/** What the voice thread reads: who is coupled, and which antennas send for a run. */
	public record Snapshot(Map<IAntenna, Coupled> coupled, Map<IAntenna, List<Endpoint>> endpoints, Map<Run, List<IAntenna>> members) {
		static final Snapshot EMPTY = new Snapshot(Map.of(), Map.of(), Map.of());

		boolean isEmpty() {
			return coupled.isEmpty();
		}
	}

	private static volatile Snapshot snapshot = Snapshot.EMPTY;
	/** Runs found so far in each level, by every block of them; dropped when the level's index changes. */
	private static final Map<ResourceKey<Level>, LevelRuns> RUNS = new HashMap<>();
	/** The run a passive antenna is passing a handheld's voice out of, while it does, so the run's own handhelds are left out. */
	private static final ThreadLocal<Run> RELAYING = new ThreadLocal<>();

	private static final class LevelRuns {
		int version = -1;
		final Long2ObjectOpenHashMap<Run> bySegment = new Long2ObjectOpenHashMap<>();
	}

	private LeakyFeeders() {}

	/** The current snapshot (for /rcdebug and the GameTests). */
	public static Snapshot snapshot() {
		return snapshot;
	}

	// -------------------- Server thread --------------------

	@SubscribeEvent(priority = EventPriority.LOW)
	public static void onServerTick(ServerTickEvent.Post event) {
		if(event.getServer().getTickCount() % EVERY_TICKS != 0)
			return;
		long perf = RcPerf.begin();
		update(event.getServer().getAllLevels(), event.getServer().getTickCount());
		RcPerf.end("leaky_feeder", perf);
	}

	/** Matches handhelds to the cable in {@code levels} now (the tick does it every {@link #EVERY_TICKS}; GameTests call it). */
	public static void update(Iterable<ServerLevel> levels, long tick) {
		Map<ResourceKey<Level>, ServerLevel> withCable = new HashMap<>();
		for(ServerLevel level : levels) {
			LeakyFeederIndex index = LeakyFeederIndex.peek(level);
			if(index != null && !index.isEmpty())
				withCable.put(level.dimension(), level);
			else
				RUNS.remove(level.dimension());
		}
		if(withCable.isEmpty()) {
			snapshot = Snapshot.EMPTY;
			return;
		}
		double range = RadiocraftServerConfig.LEAKY_FEEDER_RANGE.get();
		Map<IAntenna, Coupled> coupled = new IdentityHashMap<>();
		Set<IAntenna> handhelds;
		Set<IAntenna> all = AntennaNetworkManager.getNetwork(AntennaNetworkManager.VHF_ID).allAntennas();
		synchronized(all) {
			handhelds = new HashSet<>(all);
		}
		for(IAntenna antenna : handhelds) {
			if(antenna.getPlayer() == null && !(antenna instanceof DockedHandheld))
				continue; // Handhelds only: in a hand, or docked in a desk charger.
			IAntenna.AntennaPos at = antenna.getAntennaPos();
			if(at == null || !(at.level() instanceof ServerLevel level) || !withCable.containsKey(level.dimension()))
				continue;
			Coupled c = couple(level, antenna, range);
			if(c != null)
				coupled.put(antenna, c);
		}
		Map<IAntenna, List<Endpoint>> endpoints = new IdentityHashMap<>();
		Map<Run, List<IAntenna>> members = new IdentityHashMap<>();
		for(Map.Entry<IAntenna, Coupled> entry : coupled.entrySet()) {
			Run run = entry.getValue().run();
			List<IAntenna> list = members.get(run);
			if(list == null) {
				members.put(run, list = new ArrayList<>());
				ServerLevel level = withCable.get(run.level);
				if(run.resolvedTick == Long.MIN_VALUE || tick - run.resolvedTick >= RESOLVE_TICKS || tick < run.resolvedTick)
					resolve(level, run, tick);
				for(Map.Entry<IAntenna, Endpoint> ep : run.endpoints.entrySet())
					endpoints.computeIfAbsent(ep.getKey(), k -> new ArrayList<>(1)).add(ep.getValue());
			}
			list.add(entry.getKey());
		}
		members.replaceAll((run, list) -> List.copyOf(list));
		endpoints.replaceAll((antenna, list) -> List.copyOf(list));
		snapshot = coupled.isEmpty() ? Snapshot.EMPTY
				: new Snapshot(Collections.unmodifiableMap(coupled), Collections.unmodifiableMap(endpoints), Collections.unmodifiableMap(members));
	}

	/** {@code antenna}'s coupling to the nearest radiating coax in range, or null for none. */
	@Nullable
	private static Coupled couple(ServerLevel level, IAntenna antenna, double range) {
		Vec3 eye;
		boolean docked = antenna.getPlayer() == null;
		Player player = antenna.getPlayer();
		if(player != null)
			eye = player.getEyePosition();
		else
			eye = antenna.getAntennaPos().world().getCenter();
		LeakyFeederIndex index = LeakyFeederIndex.of(level);
		long nearest = index.nearest(eye.x, eye.y, eye.z, range);
		if(nearest == Long.MIN_VALUE)
			return null;
		BlockPos segment = BlockPos.of(nearest);
		Vec3 to = segment.getCenter();
		double distance = eye.distanceTo(to);
		Vec3 from = docked && distance > 0.75D ? eye.add(to.subtract(eye).normalize().scale(0.75D)) : eye; // Out of the charger's own block.
		boolean inSight = inSight(level, from, to, segment);
		double coupling = FeederMath.coupling(distance, range, inSight);
		if(coupling <= 0.0D)
			return null;
		Run run = runAt(level, index, nearest);
		return run == null ? null : new Coupled(run, nearest, coupling);
	}

	private static boolean inSight(ServerLevel level, Vec3 from, Vec3 to, BlockPos segment) {
		BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
		return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(segment);
	}

	/** The run the radiating coax at {@code segment} belongs to, followed along the cable's own links. */
	@Nullable
	static Run runAt(ServerLevel level, LeakyFeederIndex index, long segment) {
		LevelRuns runs = RUNS.computeIfAbsent(level.dimension(), k -> new LevelRuns());
		if(runs.version != index.version()) {
			runs.bySegment.clear(); // The cable changed somewhere in the level: work the runs out again as they are wanted.
			runs.version = index.version();
		}
		Run run = runs.bySegment.get(segment);
		if(run != null)
			return run;
		BlockState start = level.getBlockState(BlockPos.of(segment));
		if(!(start.getBlock() instanceof RadiatingCoaxBlock))
			return null;
		LongOpenHashSet found = new LongOpenHashSet();
		LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
		found.add(segment);
		queue.enqueue(segment);
		while(!queue.isEmpty() && found.size() < MAX_RUN) {
			BlockPos pos = BlockPos.of(queue.dequeueLong());
			BlockState state = level.getBlockState(pos);
			if(!(state.getBlock() instanceof RadiatingCoaxBlock kind))
				continue;
			for(BlockPos next : WireUtils.walkLinks(level, new Strand(pos, kind), state).keySet()) {
				long n = next.asLong();
				if(index.contains(n) && found.add(n))
					queue.enqueue(n);
			}
		}
		run = new Run(level.dimension(), found, segment, index.version());
		for(long p : found)
			runs.bySegment.put(p, run);
		return run;
	}

	/** Looks along the run's coax for what it serves: antennas, and radios with none (their bare connector). */
	static void resolve(ServerLevel level, Run run, long tick) {
		run.resolvedTick = tick;
		java.util.concurrent.atomic.AtomicReference<Map<BENetworkObject, net.minecraft.core.Direction>> found = new java.util.concurrent.atomic.AtomicReference<>(Map.of());
		WireUtils.loadedOnly(() -> found.set(WireUtils.getConnections(level, BlockPos.of(run.anchor), object -> true, WireUtils.coaxWires())));
		boolean station = false;
		for(BENetworkObject object : found.get().keySet())
			if(object instanceof RadioNetworkObject)
				station = true;
		Map<IAntenna, Endpoint> endpoints = new IdentityHashMap<>();
		for(BENetworkObject object : found.get().keySet()) {
			if(object instanceof AntennaNetworkObject antenna && antenna.getAntenna() != null)
				endpoints.put(antenna.getAntenna(), new Endpoint(run, object.getPos().asLong(), !station));
			else if(object instanceof RadioNetworkObject radio && radio.getAntennas().isEmpty()
					&& level.getBlockEntity(object.getPos()) instanceof RadioBlockEntity be && be.getBareConnector() != null)
				endpoints.put(be.getBareConnector(), new Endpoint(run, object.getPos().asLong(), false));
		}
		run.passive = !station;
		run.endpoints = Collections.unmodifiableMap(endpoints);
	}

	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		snapshot = Snapshot.EMPTY;
		RUNS.clear();
	}

	// -------------------- Voice thread (any thread): read the snapshot only --------------------

	private static boolean feeds(@Nullable Band band) {
		return band != null && band.isVhf();
	}

	private static double along(long a, long b, float hz) {
		return FeederMath.alongFactor(FeederMath.steps(a, b), hz, RadiocraftServerConfig.COAX_LOSS.get(), RadiocraftServerConfig.LEAKY_FEEDER_LOSS_SCALE.get());
	}

	/**
	 * The strength {@code sender} (an antenna or bare connector of a station on a feeder's coax) puts into
	 * {@code destination}: {@code existing} (its own path), or the path along the cable if that is stronger.
	 * {@code transmitted} is the share the station puts on its coax (match, coax and power).
	 */
	public static double toward(IAntenna sender, @Nullable IAntenna destination, Band band, float hz, double transmitted, double existing) {
		Snapshot s = snapshot;
		if(s.isEmpty() || destination == null || !feeds(band))
			return existing;
		List<Endpoint> eps = s.endpoints().get(sender);
		Coupled c = eps == null ? null : s.coupled().get(destination);
		if(c == null)
			return existing;
		for(Endpoint ep : eps)
			if(ep.run() == c.run() && !ep.passive())
				existing = Math.max(existing, Math.min(1.0D, transmitted * along(ep.pos(), c.segment(), hz) * c.coupling()));
		return existing;
	}

	/** As {@link #toward}, the other way: what {@code receiver} (an antenna or bare connector on a feeder's coax) hears of {@code source}. */
	public static double from(@Nullable IAntenna source, IAntenna receiver, Band band, float hz, double existing) {
		Snapshot s = snapshot;
		if(s.isEmpty() || source == null || !feeds(band))
			return existing;
		List<Endpoint> eps = s.endpoints().get(receiver);
		Coupled c = eps == null ? null : s.coupled().get(source);
		if(c == null)
			return existing;
		for(Endpoint ep : eps)
			if(ep.run() == c.run() && !ep.passive())
				existing = Math.max(existing, Math.min(1.0D, c.coupling() * along(ep.pos(), c.segment(), hz)));
		return existing;
	}

	/** What one handheld puts into another: {@code existing}, or through the cable if both are coupled to one run and that is stronger. */
	public static double between(IAntenna a, IAntenna b, Band band, float hz, double existing) {
		Snapshot s = snapshot;
		if(s.isEmpty() || a == b || !feeds(band))
			return existing;
		Coupled ca = s.coupled().get(a);
		if(ca == null)
			return existing;
		Coupled cb = s.coupled().get(b);
		if(cb == null || cb.run() != ca.run())
			return existing;
		return Math.max(existing, Math.min(1.0D, ca.coupling() * cb.coupling() * along(ca.segment(), cb.segment(), hz)));
	}

	/**
	 * A passive feeder (an antenna and radiating coax, no radio): {@code antenna} has just heard {@code packet}. From a
	 * handheld coupled to its run, the voice goes out of the antenna; from anywhere else, it goes down the cable to the
	 * run's coupled handhelds. Both with the passive loss on top of the loss along the cable.
	 */
	public static void relay(StaticAntenna antenna, AntennaVoicePacket packet) {
		Snapshot s = snapshot;
		if(s.isEmpty() || !feeds(packet.getBand()) || RELAYING.get() != null)
			return;
		List<Endpoint> eps = s.endpoints().get(antenna);
		if(eps == null)
			return;
		double passive = FeederMath.dbFactor(RadiocraftServerConfig.LEAKY_FEEDER_PASSIVE_LOSS_DB.get());
		float hz = packet.getFrequency();
		Coupled talker = packet.getSource() == null ? null : s.coupled().get(packet.getSource());
		for(Endpoint ep : eps) {
			if(!ep.passive())
				continue;
			if(talker != null) {
				if(talker.run() != ep.run())
					continue;
				float power = (float)(talker.coupling() * along(ep.pos(), talker.segment(), hz) * passive);
				RELAYING.set(ep.run());
				try {
					antenna.transmitAudioPacket(packet.getVoiceLevel(), packet.getRawAudio(), packet.getBand(), hz, packet.getSourcePlayer(), packet.getCtcssTone(), power);
				}
				finally {
					RELAYING.remove();
				}
				continue;
			}
			List<IAntenna> handhelds = s.members().get(ep.run());
			if(handhelds == null || packet.getStrength() <= 0.0D)
				continue;
			short[] audio = packet.getRawAudio();
			for(IAntenna handheld : handhelds) {
				Coupled c = s.coupled().get(handheld);
				double strength = Math.min(1.0D, packet.getStrength() * passive * along(ep.pos(), c.segment(), hz) * c.coupling());
				AntennaVoicePacket down = new AntennaVoicePacket(packet.getVoiceLevel(), audio, packet.getBand(), hz, strength, antenna, packet.getSourcePlayer(), packet.getCtcssTone()).shareAudio();
				down.setDestination(handheld);
				handheld.receiveAudioPacket(down);
			}
		}
	}

	/** True while a passive antenna sends a handheld's voice out, for a destination coupled to that same run (it hears the talker through the cable). */
	public static boolean skipRelayTo(IAntenna destination) {
		Run relaying = RELAYING.get();
		if(relaying == null)
			return false;
		Coupled c = snapshot.coupled().get(destination);
		return c != null && c.run() == relaying;
	}
}
