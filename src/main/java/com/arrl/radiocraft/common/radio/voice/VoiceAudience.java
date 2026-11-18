package com.arrl.radiocraft.common.radio.voice;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.compat.sable.Sublevels;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where the players are, so a radio's speaker skips mixing and encoding audio nobody stands near enough to hear (1.14
 * step 4: every receiving radio rendered and Opus-encoded each frame of a broadcast station whether anyone was there
 * or not). A snapshot taken on the game thread every few ticks, read from any thread (the voice thread plays players'
 * voices). A speaker counts as heard out to its channel's distance plus {@link #MARGIN}, so someone walking or flying
 * up between snapshots hears it from the edge.
 */
@EventBusSubscriber(modid = Radiocraft.MOD_ID)
public final class VoiceAudience {

	/** Blocks past a speaker's hearing distance that still count, for players moving between snapshots. */
	public static final double MARGIN = 24.0D;
	private static final int EVERY_TICKS = 5;

	/** Each level with players in it: x, y, z of each player in turn. */
	private static volatile Map<ResourceKey<Level>, double[]> players = Map.of();

	private VoiceAudience() {}

	@SubscribeEvent
	public static void onServerTick(ServerTickEvent.Post event) {
		if(event.getServer().getTickCount() % EVERY_TICKS != 0)
			return;
		Map<ResourceKey<Level>, double[]> now = new HashMap<>();
		for(ServerLevel level : event.getServer().getAllLevels()) {
			List<ServerPlayer> list = level.players();
			if(list.isEmpty())
				continue;
			double[] at = new double[list.size() * 3];
			for(int i = 0; i < list.size(); i++) {
				ServerPlayer player = list.get(i);
				at[i * 3] = player.getX();
				at[i * 3 + 1] = player.getEyeY();
				at[i * 3 + 2] = player.getZ();
			}
			now.put(level.dimension(), at);
		}
		players = now;
	}

	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		players = Map.of();
	}

	/**
	 * True when a player in {@code level} is within {@code distance + MARGIN} of the point {@code (x, y, z)} in a
	 * radio's block grid, moved by {@code frame} when the radio rides a Sable ship.
	 */
	public static boolean heard(ResourceKey<Level> level, Sublevels.Frame frame, double x, double y, double z, double distance) {
		double[] at = players.get(level);
		if(at == null)
			return false;
		if(!frame.isGround()) {
			Vec3 moved = frame.apply(new Vec3(x, y, z));
			x = moved.x;
			y = moved.y;
			z = moved.z;
		}
		return within(at, x, y, z, distance + MARGIN);
	}

	/** True when one of the {@code at} points (x, y, z in turn) is within {@code range} of {@code (x, y, z)}. */
	static boolean within(double[] at, double x, double y, double z, double range) {
		double r2 = range * range;
		for(int i = 0; i + 2 < at.length; i += 3) {
			double dx = at[i] - x, dy = at[i + 1] - y, dz = at[i + 2] - z;
			if(dx * dx + dy * dy + dz * dz <= r2)
				return true;
		}
		return false;
	}
}
