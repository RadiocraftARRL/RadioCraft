package com.arrl.radiocraft.common.club;

import com.arrl.radiocraft.common.computer.Logbook;
import com.arrl.radiocraft.common.logbook.PlayerLogs;
import com.arrl.radiocraft.compat.opac.OpacCompat;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Ham clubs (2026-11-29): with Open Parties and Claims, a party is a club. This keeps each club's callsign (set by the
 * party's owner, /radiocraft club callsign); the club's shared log is a {@link PlayerLogs} under the party's id, which
 * every verified contact a member makes also goes into ({@link #alsoLog}), noted with the member's callsign.
 */
public final class Clubs extends SavedData {

	public static final String SAVE_NAME = "radiocraft_clubs";

	private final Map<UUID, String> callsigns = new HashMap<>();

	public static SavedData.Factory<Clubs> factory() {
		return new SavedData.Factory<>(Clubs::new, Clubs::load, null);
	}

	public static Clubs of(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(factory(), SAVE_NAME);
	}

	/** The club callsign of the party {@code club}, "" if none set. */
	public String callsign(UUID club) {
		return callsigns.getOrDefault(club, "");
	}

	public void setCallsign(UUID club, String callsign) {
		if(callsign == null || callsign.isEmpty())
			callsigns.remove(club);
		else
			callsigns.put(club, callsign);
		setDirty();
	}

	/** The club log of the party {@code club}. */
	public static PlayerLogs log(MinecraftServer server, UUID club) {
		return PlayerLogs.of(server, club);
	}

	/**
	 * {@code entry}, just logged for {@code player} (as {@code operatorCall}), also into their club's log, noted
	 * "op CALL". Nothing without Open Parties and Claims, its switch, or a party.
	 */
	public static void alsoLog(MinecraftServer server, UUID player, String operatorCall, Logbook.Entry entry) {
		OpacCompat.Club club = OpacCompat.clubOf(server, player);
		if(club == null)
			return;
		String notes = "op " + operatorCall + (entry.notes().isEmpty() ? "" : " " + entry.notes());
		log(server, club.id()).log(new Logbook.Entry(entry.utcMillis(), entry.gameTime(), entry.call(), entry.frequencyMhz(), entry.mode(),
				entry.rstSent(), entry.rstReceived(), notes, entry.where(), entry.flags(), entry.myRef(), entry.theirRef()), false);
	}

	/** The club {@code player} is in, or null. */
	@Nullable
	public static OpacCompat.Club clubOf(MinecraftServer server, UUID player) {
		return OpacCompat.clubOf(server, player);
	}

	private static Clubs load(CompoundTag tag, HolderLookup.Provider registries) {
		Clubs clubs = new Clubs();
		CompoundTag calls = tag.getCompound("callsigns");
		for(String key : calls.getAllKeys()) {
			try {
				clubs.callsigns.put(UUID.fromString(key), calls.getString(key));
			}
			catch(IllegalArgumentException ignored) {
			}
		}
		return clubs;
	}

	@Override
	public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
		CompoundTag calls = new CompoundTag();
		callsigns.forEach((club, call) -> calls.putString(club.toString(), call));
		tag.put("callsigns", calls);
		return tag;
	}
}
