package com.arrl.radiocraft.common.radio.distant;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.common.perf.RcPerf;
import com.arrl.radiocraft.common.radio.Band;
import com.arrl.radiocraft.common.radio.antenna.CabinetAntenna;
import com.arrl.radiocraft.common.radio.tape.OggDecoder;
import com.arrl.radiocraft.common.radio.voice.Modulation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Far-away stations on the air in every world (2026-11-20): the Buzzer on 4625 kHz and W1AW's code practice. Each is a
 * station at a spot far from the world spawn (server config), sent like a commercial module's whether or not anything
 * is loaded there, so players hear it the way they would hear any distant station: by skip, when and where the band
 * is open. Overworld only.
 */
@EventBusSubscriber(modid = Radiocraft.MOD_ID)
public final class DistantStations {

	public static final float BUZZER_HZ = 4_625_000.0F;
	/** W1AW's Morse frequencies on the bands RadioCraft has. */
	public static final float[] W1AW_HZ = { 3_581_500.0F, 7_047_500.0F, 14_047_500.0F, 28_067_500.0F };
	public static final UUID BUZZER_ID = UUID.nameUUIDFromBytes("radiocraft-distant-buzzer".getBytes(StandardCharsets.UTF_8));
	public static final UUID W1AW_ID = UUID.nameUUIDFromBytes("radiocraft-distant-w1aw".getBytes(StandardCharsets.UTF_8));
	/** The recordings of its voice, in assets/radiocraft/sounds/buzzer. */
	private static final List<String> BUZZER_RECORDINGS = List.of("message_2013_01_24", "message_2023_11_20");
	private static final int HEIGHT = 120;

	private static Live buzzer, w1aw;
	private static volatile List<List<short[]>> recordings;
	private static W1awPractice practice;

	private DistantStations() {}

	private record Live(CabinetAntenna antenna, BlockPos pos, Object program) {}

	/** Where a station is: its config's "x,z", or {@code dx} blocks east of the world spawn. */
	static BlockPos position(ServerLevel level, String configured, int dx) {
		if(configured != null && !configured.isBlank()) {
			String[] parts = configured.split(",");
			if(parts.length == 2) {
				try {
					return new BlockPos(Integer.parseInt(parts[0].strip()), HEIGHT, Integer.parseInt(parts[1].strip()));
				}
				catch(NumberFormatException ignored) {
					Radiocraft.LOGGER.warn("Distant station position '{}' is not \"x,z\"; using the default", configured);
				}
			}
		}
		BlockPos spawn = level.getSharedSpawnPos();
		return new BlockPos(spawn.getX() + dx, HEIGHT, spawn.getZ());
	}

	/** The Buzzer's spot in {@code level}. */
	public static BlockPos buzzerPos(ServerLevel level) {
		return position(level, RadiocraftServerConfig.BUZZER_POSITION.get(), 3000);
	}

	/** W1AW's spot in {@code level}. */
	public static BlockPos w1awPos(ServerLevel level) {
		return position(level, RadiocraftServerConfig.W1AW_POSITION.get(), -2500);
	}

	/** The recordings of the Buzzer's voice, decoded once (they are small). */
	static List<List<short[]>> recordings() {
		List<List<short[]>> made = recordings;
		if(made == null) {
			made = new ArrayList<>();
			for(String name : BUZZER_RECORDINGS)
				try(InputStream in = DistantStations.class.getResourceAsStream("/assets/" + Radiocraft.MOD_ID + "/sounds/buzzer/" + name + ".ogg")) {
					if(in != null)
						made.add(BuzzerProgram.split(OggDecoder.decode(in)));
				}
				catch(Exception | LinkageError e) { // A dev server has no JOrbis (the jar shades it): the buzz alone.
					Radiocraft.LOGGER.warn("Could not read the Buzzer recording {}: {}", name, e.toString());
					break;
				}
			recordings = made = List.copyOf(made);
		}
		return made;
	}

	/** The W1AW practice texts: the server's file if it has one. */
	public static synchronized W1awPractice practice() {
		if(practice == null) {
			String name = RadiocraftServerConfig.W1AW_PRACTICE_FILE.get();
			practice = new W1awPractice(name == null || name.isBlank() ? null : FMLPaths.CONFIGDIR.get().resolve(name));
		}
		return practice;
	}

	private static void tick(ServerLevel level) {
		long now = level.getGameTime();
		int count = now % 2 == 0 ? 3 : 2; // 2.5 frames of 20 ms per 50 ms tick.
		buzzer = keep(level, buzzer, RadiocraftServerConfig.BUZZER_ENABLED.get(), buzzerPos(level), BUZZER_HZ,
				() -> new BuzzerProgram(level.getSeed(), DistantStations::recordings));
		if(buzzer != null) {
			Band band = Band.getBand(BUZZER_HZ);
			if(band != null)
				send(level, buzzer, ((BuzzerProgram)buzzer.program()).frames(now, count), band, BUZZER_HZ, Modulation.AM, BUZZER_ID);
		}
		w1aw = keep(level, w1aw, RadiocraftServerConfig.W1AW_ENABLED.get(), w1awPos(level), W1AW_HZ[0],
				() -> new W1awProgram(() -> practice().next()));
		if(w1aw != null) {
			List<short[]> frames = ((W1awProgram)w1aw.program()).frames(level.getDayTime(), count);
			if(!frames.isEmpty())
				for(float hz : W1AW_HZ) {
					Band band = Band.getBand(hz);
					if(band != null)
						send(level, w1aw, frames, band, hz, Modulation.SSB, W1AW_ID);
				}
		}
	}

	/** The station, started, moved or stopped as the config says. */
	private static Live keep(ServerLevel level, Live live, boolean enabled, BlockPos pos, float hz, java.util.function.Supplier<Object> program) {
		if(!enabled || Band.getBand(hz) == null) {
			if(live != null)
				live.antenna().unregister();
			return null;
		}
		if(live != null && live.pos().equals(pos))
			return live;
		if(live != null)
			live.antenna().unregister();
		CabinetAntenna antenna = new CabinetAntenna(level, pos);
		antenna.register(Band.getBand(hz));
		Object made = program.get();
		if(made instanceof BuzzerProgram) // Hearing it earns the Numbers Station advancement, as it should.
			com.arrl.radiocraft.common.advancements.ContactTracker.numbersStation(BUZZER_ID);
		return new Live(antenna, pos, made);
	}

	private static void send(ServerLevel level, Live live, List<short[]> frames, Band band, float hz, Modulation modulation, UUID id) {
		Modulation wasMode = Modulation.push(modulation);
		Boolean wasSideband = Modulation.pushLowerSideband(hz < 10_000_000.0F);
		try {
			live.antenna().transmitAudioFrames(() -> level, frames, band, hz, id);
		}
		finally {
			Modulation.pop(wasMode);
			Modulation.popLowerSideband(wasSideband);
		}
	}

	/** W1AW's program, for /rcdebug and GameTests; null while it is off. */
	public static W1awProgram w1aw() {
		Live live = w1aw;
		return live == null ? null : (W1awProgram)live.program();
	}

	/** The Buzzer's program, for /rcdebug and GameTests; null while it is off. */
	public static BuzzerProgram buzzer() {
		Live live = buzzer;
		return live == null ? null : (BuzzerProgram)live.program();
	}

	@SubscribeEvent
	public static void onLevelTick(LevelTickEvent.Post event) {
		if(!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD)
			return;
		long perf = RcPerf.begin();
		tick(level);
		RcPerf.end("distant_stations", perf);
	}

	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		if(buzzer != null)
			buzzer.antenna().unregister();
		if(w1aw != null)
			w1aw.antenna().unregister();
		buzzer = w1aw = null;
		synchronized(DistantStations.class) {
			practice = null;
		}
	}
}
