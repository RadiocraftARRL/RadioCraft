package com.arrl.radiocraft.common.computer.apps;

import com.arrl.radiocraft.common.blockentities.radio.CommercialMobileBlockEntity;
import com.arrl.radiocraft.common.blockentities.radio.HFRadioAllBandBlockEntity;
import com.arrl.radiocraft.common.blockentities.radio.HFRadioBlockEntity;
import com.arrl.radiocraft.common.blockentities.radio.RadioBlockEntity;
import com.arrl.radiocraft.common.computer.ComputerAppHandler;
import com.arrl.radiocraft.common.computer.ComputerContext;
import com.arrl.radiocraft.common.computer.ComputerReply;
import com.arrl.radiocraft.common.computer.Logbook;
import com.arrl.radiocraft.common.radio.Callsigns;
import com.arrl.radiocraft.common.radio.StationsHeard;
import com.arrl.radiocraft.common.radio.commercial.CommercialChannel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import com.arrl.radiocraft.common.logbook.PlayerLogs;

/**
 * The logbook's server side (1.12 step 6): the stations the radios wired to the computer heard talking lately, so a
 * contact can be filled in from them ({@code heard}). Each comes with its callsign (the player's, else their name),
 * the frequency, the radio's mode and a signal report worked out from how strong it was against the radio's noise.
 * <ul>
 * <li>{@code heard}: {@code stations}, a list of {@code call}, {@code player} (the name, if known), {@code mhz},
 * {@code mode}, {@code rst}, {@code ago} (seconds since last heard), {@code radio} (its block's translation key) and,
 * when known, {@code where} ({@link Logbook.Where}, coarse: grid, dimension, biome, rounded distance, from the
 * snapshot the radio took when it heard them, computer batch 3C; never coordinates), most recent
 * first; and {@code radios}, how many radios are wired.</li>
 * </ul>
 */
public final class LogbookHandler implements ComputerAppHandler {

	/** How far back the logbook looks: ten minutes. */
	public static final long HEARD_WITHIN_TICKS = 20L * 60L * 10L;
	/** Most stations offered. */
	private static final int MAX_STATIONS = 24;

	private record Row(StationsHeard.Heard heard, RadioBlockEntity radio) {}

	@Override
	public void handle(ComputerContext context, String action, CompoundTag data, ComputerReply reply) {
		switch(action) {
			case "heard" -> reply.ok(heard(context));
			case "mine" -> reply.ok(mine(context));
			case "mine.version" -> {
				CompoundTag out = new CompoundTag();
				out.putInt("version", PlayerLogs.of(context.server(), context.player().getUUID()).version());
				reply.ok(out);
			}
			case "mine.add", "mine.edit", "mine.remove" -> change(context, action, data, reply);
			case "club" -> club(context, reply);
			case "qsl.templates" -> reply.ok(templates(context));
			case "qsl.fill" -> fillQsl(context, data, reply);
			default -> reply.error("unknown_request", action);
		}
	}

	// -------------------- THE PLAYER'S OWN LOG (2026-11-21) --------------------

	/**
	 * The player's own log ({@code log}: the compressed NBT of it, small enough for one packet at 4000 contacts),
	 * its {@code version}, how many contacts went in by themselves since they last looked ({@code unseen}, now
	 * seen), the {@code capacity} and the VOTA village the computer is in ({@code ref}, "" if none).
	 */
	static CompoundTag mine(ComputerContext context) {
		PlayerLogs mine = PlayerLogs.of(context.server(), context.player().getUUID());
		CompoundTag out = new CompoundTag();
		out.putByteArray("log", com.arrl.radiocraft.common.computer.ComputerFileFormats.nbt(mine.log().toTag()));
		out.putInt("version", mine.version());
		out.putInt("unseen", mine.unseen());
		out.putInt("capacity", mine.log().capacity());
		out.putString("ref", com.arrl.radiocraft.common.logbook.Vota.refAt(context.level(), context.pos()));
		mine.seen();
		return out;
	}

	/**
	 * The player's club's shared log (Open Parties and Claims, 2026-11-29), as {@link #mine} gives the player's own:
	 * read only on the computer. {@code club}: the party's name. Error {@code no_club} without a party.
	 */
	private static void club(ComputerContext context, ComputerReply reply) {
		com.arrl.radiocraft.compat.opac.OpacCompat.Club club = com.arrl.radiocraft.common.club.Clubs.clubOf(context.server(), context.player().getUUID());
		if(club == null) {
			reply.error("no_club");
			return;
		}
		PlayerLogs log = com.arrl.radiocraft.common.club.Clubs.log(context.server(), club.id());
		CompoundTag out = new CompoundTag();
		out.putByteArray("log", com.arrl.radiocraft.common.computer.ComputerFileFormats.nbt(log.log().toTag()));
		out.putInt("version", log.version());
		out.putInt("capacity", log.log().capacity());
		out.putString("club", club.name());
		reply.ok(out);
	}

	/** {@code mine.add} {@code entry}; {@code mine.edit} {@code index}, {@code old}, {@code entry}; {@code mine.remove} {@code index}, {@code old}. */
	private static void change(ComputerContext context, String action, CompoundTag data, ComputerReply reply) {
		PlayerLogs mine = PlayerLogs.of(context.server(), context.player().getUUID());
		Logbook.Entry entry = Logbook.Entry.fromTag(data.getCompound("entry")), old = Logbook.Entry.fromTag(data.getCompound("old"));
		int index = data.getInt("index");
		if(action.equals("mine.add") && !mine.addByHand(entry)) {
			reply.error("log_full");
			return;
		}
		boolean done = switch(action) {
			case "mine.add" -> true;
			case "mine.edit" -> mine.edit(index, old, entry);
			default -> mine.remove(index, old);
		};
		if(!done) {
			reply.error("log_changed");
			return;
		}
		CompoundTag out = new CompoundTag();
		out.putInt("version", mine.version());
		reply.ok(out);
	}

	// -------------------- FILL OUT A QSL CARD (2026-11-21) --------------------

	/** The QSL Designer's templates on the computer's disk: {@code templates}, a list of {@code name}, {@code call}. */
	static CompoundTag templates(ComputerContext context) {
		ListTag list = new ListTag();
		for(com.arrl.radiocraft.common.computer.ComputerStorage.FileEntry file : context.files().list(com.arrl.radiocraft.common.qsl.QslCards.EXTENSION)) {
			com.arrl.radiocraft.common.qsl.QslCard card = com.arrl.radiocraft.common.qsl.QslCards.fromFile(file.data());
			if(card == null || !card.blank())
				continue; // A card that came in, not a template.
			CompoundTag t = new CompoundTag();
			t.putString("name", file.name());
			t.putString("call", card.design().call());
			list.add(t);
		}
		CompoundTag out = new CompoundTag();
		out.put("templates", list);
		return out;
	}

	/**
	 * {@code qsl.fill} {@code name} (a template), {@code entry} (a contact), and {@code index} and {@code mine} when it
	 * is a line of the player's own log: prints one card of the template filled in for the contact on the scanner (to,
	 * band, frequency, mode, the report sent, the date and time of the contact, the VOTA references), not signed, so
	 * the player looks it over and signs it. A line of their own log is marked QSL sent.
	 */
	static void fillQsl(ComputerContext context, CompoundTag data, ComputerReply reply) {
		String name = com.arrl.radiocraft.common.computer.ComputerStorage.normalise(data.getString("name"));
		com.arrl.radiocraft.common.qsl.QslCard template = name == null ? null : com.arrl.radiocraft.common.qsl.QslCards.fromFile(context.files().read(name));
		if(template == null || !template.blank()) {
			reply.error("qsl_not_a_card");
			return;
		}
		com.arrl.radiocraft.common.blockentities.ScannerBlockEntity scanner = context.scanner();
		if(scanner == null) {
			reply.error("no_scanner");
			return;
		}
		Logbook.Entry entry = Logbook.Entry.fromTag(data.getCompound("entry"));
		String from = com.arrl.radiocraft.common.logbook.AutoLog.call(context.server(), context.player().getUUID());
		com.arrl.radiocraft.common.qsl.QslCard card = filled(template, entry, from);
		int[] printed = new int[1];
		com.arrl.radiocraft.common.blockentities.ScannerBlockEntity.Result result = scanner.printCards(card, 1, printed);
		if(result != com.arrl.radiocraft.common.blockentities.ScannerBlockEntity.Result.OK) {
			reply.error(result.key());
			return;
		}
		if(data.getBoolean("mine"))
			PlayerLogs.of(context.server(), context.player().getUUID()).markQslSent(data.getInt("index"), entry);
		reply.ok(new CompoundTag());
	}

	/** {@code template} filled in for {@code entry} by {@code from} (written in when the template has no call printed). */
	public static com.arrl.radiocraft.common.qsl.QslCard filled(com.arrl.radiocraft.common.qsl.QslCard template, Logbook.Entry entry, String from) {
		String notes = !entry.myRef().isEmpty() ? "FROM " + entry.myRef() : !entry.theirRef().isEmpty() ? "TO " + entry.theirRef() : "";
		com.arrl.radiocraft.common.qsl.QslCard.Fill fill = new com.arrl.radiocraft.common.qsl.QslCard.Fill(template.design().call().isEmpty() ? from : "",
				entry.call(), entry.band(), entry.frequencyMhz() > 0.0D ? com.arrl.radiocraft.common.computer.FrequencyList.mhz(entry.frequencyMhz()) : "",
				entry.mode(), entry.rstSent(), notes, entry.utcMillis(), entry.gameTime(), "", false);
		return new com.arrl.radiocraft.common.qsl.QslCard(template.design(), fill, false);
	}

	public static CompoundTag heard(ComputerContext context) {
		List<RadioBlockEntity> radios = context.linked(RadioBlockEntity.class);
		long now = context.level().getGameTime();
		UUID self = context.player().getUUID();
		List<Row> rows = new ArrayList<>();
		for(RadioBlockEntity radio : radios)
			for(StationsHeard.Heard heard : radio.getStationsHeard().recent(now, HEARD_WITHIN_TICKS))
				if(!heard.player().equals(self))
					rows.add(new Row(heard, radio));
		rows.sort(Comparator.comparingLong((Row row) -> row.heard().lastGameTime()).reversed());
		ListTag list = new ListTag();
		List<UUID> seen = new ArrayList<>();
		MinecraftServer server = context.server();
		for(Row row : rows) {
			if(list.size() >= MAX_STATIONS)
				break;
			StationsHeard.Heard heard = row.heard();
			if(seen.contains(heard.player())) // Heard on two radios: the latest only.
				continue;
			seen.add(heard.player());
			String mode = mode(row.radio());
			CompoundTag entry = new CompoundTag();
			String name = playerName(server, heard.player());
			String call = Callsigns.playerCallsign(server, heard.player());
			entry.putString("call", call != null ? call : name.toUpperCase(java.util.Locale.ROOT));
			entry.putString("player", name);
			entry.putDouble("mhz", heard.frequencyHz() / 1e6);
			entry.putString("mode", mode);
			entry.putString("rst", Logbook.rst(heard.strength(), row.radio().getNoiseFloor(false), mode.equals("CW")));
			entry.putLong("ago", Math.max(0L, (now - heard.lastGameTime()) / 20L));
			entry.putString("radio", row.radio().getBlockState().getBlock().getDescriptionId());
			Logbook.Where where = where(server, heard, context.pos(), context.level());
			if(where.known()) // Coarse only (computer batch 3C): grid, dimension, biome at the grid's centre, distance to 100 blocks.
				entry.put("where", where.toTag());
			list.add(entry);
		}
		CompoundTag out = new CompoundTag();
		out.put("stations", list);
		out.putInt("radios", radios.size());
		return out;
	}

	/**
	 * Where a heard station was, coarsely, from the snapshot its radio took when the transmission arrived (never a live
	 * lookup of the player): the grid square of its antenna, the dimension, the biome at that grid square's centre
	 * (read from the biome source, no chunk is loaded) and the distance from {@code here} rounded to
	 * {@link Logbook.Where#DISTANCE_STEP}. No coordinates: this goes to the client.
	 */
	public static Logbook.Where where(MinecraftServer server, StationsHeard.Heard heard, net.minecraft.core.BlockPos here, net.minecraft.server.level.ServerLevel hereLevel) {
		if(!heard.hasPos())
			return Logbook.Where.UNKNOWN;
		String grid = com.arrl.radiocraft.common.radio.ft8.Ft8.grid(heard.x(), heard.z());
		net.minecraft.server.level.ServerLevel level = levelOf(server, heard.dimension());
		String biome = level == null ? "" : biomeAtGrid(level, grid);
		int distance = level == hereLevel ? (int)Math.sqrt(Math.pow(heard.x() - here.getX(), 2) + Math.pow(heard.z() - here.getZ(), 2)) : -1;
		return new Logbook.Where(grid, heard.dimension(), biome, distance);
	}

	/** The level with dimension id {@code id}, or null. */
	@org.jetbrains.annotations.Nullable
	public static net.minecraft.server.level.ServerLevel levelOf(MinecraftServer server, String id) {
		net.minecraft.resources.ResourceLocation location = net.minecraft.resources.ResourceLocation.tryParse(id);
		if(location == null)
			return null;
		return server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, location));
	}

	/** The biome id at the centre of {@code grid} at sea level, from the biome source (no chunk loads); "" if none. */
	public static String biomeAtGrid(net.minecraft.server.level.ServerLevel level, String grid) {
		int[] centre = com.arrl.radiocraft.common.radio.ft8.Ft8.gridCentre(grid);
		if(centre == null)
			return "";
		return level.getNoiseBiome(net.minecraft.core.QuartPos.fromBlock(centre[0]), net.minecraft.core.QuartPos.fromBlock(level.getSeaLevel()),
				net.minecraft.core.QuartPos.fromBlock(centre[1])).unwrapKey().map(key -> key.location().toString()).orElse("");
	}

	/** The log every program writes contacts to (FT8, the Net Control logger) and the Awards read. */
	public static final String LOG_FILE = "LOGBOOK.LOG";

	/**
	 * Adds {@code entries} to the computer's {@link #LOG_FILE} in one write, and tells an open Logbook to read it again
	 * (computer batch 3C, as FT8 does). Null if done, else the error key ({@code log_full} if it would pass
	 * {@link Logbook#MAX_ENTRIES}).
	 */
	@org.jetbrains.annotations.Nullable
	public static String append(com.arrl.radiocraft.common.blockentities.RadioComputerBlockEntity computer, List<Logbook.Entry> entries) {
		CompoundTag tag = computer.files().readNbt(LOG_FILE);
		Logbook book = tag == null ? new Logbook() : Logbook.fromTag(tag);
		if(book.size() + entries.size() > Logbook.MAX_ENTRIES)
			return "log_full";
		for(Logbook.Entry entry : entries)
			book.add(entry);
		com.arrl.radiocraft.common.computer.ComputerStorage.Problem problem = computer.files().writeNbt(LOG_FILE, book.toTag());
		if(problem != null)
			return problem.key();
		CompoundTag reload = new CompoundTag();
		reload.putString("file", LOG_FILE);
		computer.push(com.arrl.radiocraft.common.computer.ComputerApps.LOGBOOK, "reload", reload);
		return null;
	}

	/**
	 * Adds a program's contacts (FT8, Net Control) to {@code player}'s own log ({@link com.arrl.radiocraft.common.logbook.PlayerLogs},
	 * 2026-11-21: one contact is one line, {@link Logbook#log}), or to the computer's {@link #LOG_FILE} when no player is
	 * known; an open Logbook reads it again. Null if done, else the error key.
	 */
	@org.jetbrains.annotations.Nullable
	public static String appendFor(com.arrl.radiocraft.common.blockentities.RadioComputerBlockEntity computer, @org.jetbrains.annotations.Nullable UUID player,
			List<Logbook.Entry> entries) {
		if(player == null || !(computer.getLevel() instanceof net.minecraft.server.level.ServerLevel level))
			return append(computer, entries);
		com.arrl.radiocraft.common.logbook.PlayerLogs mine = com.arrl.radiocraft.common.logbook.PlayerLogs.of(level.getServer(), player);
		String problem = null;
		for(Logbook.Entry entry : entries)
			if(mine.log(entry, false) == Logbook.Logged.FULL)
				problem = "log_full";
		CompoundTag reload = new CompoundTag();
		reload.putString("file", "");
		computer.push(com.arrl.radiocraft.common.computer.ComputerApps.LOGBOOK, "reload", reload);
		return problem;
	}

	/** The mode the radio is in, as its display shows it: USB, LSB, CW or FM, DIG on a digital commercial channel. */
	public static String mode(RadioBlockEntity radio) {
		if(radio instanceof CommercialMobileBlockEntity mobile) {
			CommercialChannel channel = mobile.program().active();
			return channel != null && channel.digital() ? "DIG" : "FM";
		}
		if(radio instanceof HFRadioAllBandBlockEntity allBand && allBand.getFMEnabled())
			return "FM";
		if(radio.isFM())
			return "FM";
		if(radio instanceof HFRadioBlockEntity hf && hf.getCWEnabled())
			return "CW";
		return radio.isLowerSideband() ? "LSB" : "USB";
	}

	/** The player's name: online, from the callsign records, or from the profile cache; "" if unknown. */
	private static String playerName(MinecraftServer server, UUID id) {
		ServerPlayer online = server.getPlayerList().getPlayer(id);
		if(online != null)
			return online.getGameProfile().getName();
		if(server.getProfileCache() != null)
			return server.getProfileCache().get(id).map(com.mojang.authlib.GameProfile::getName).orElse("");
		return "";
	}
}
