package com.arrl.radiocraft.common.logbook;

import com.arrl.radiocraft.common.computer.Logbook;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Each player's own log (2026-11-21, maintainer: one log per player, kept on the server, that the Logbook item and the
 * computer's LOGBOOK program both show): the overworld's {@code radiocraft_log_<uuid>} data, one file per player, so a
 * server with many players loads and saves only the logs in use. Up to {@link Logbook#PLAYER_MAX_ENTRIES} contacts.
 * <p>
 * Verified contacts go in by themselves ({@link AutoLog}); a player adds and edits by hand from the book or the
 * program. An edit names the contact it changes as it was ({@code old}), so two screens open on one log never change
 * the wrong line: an edit of a line that changed meanwhile is refused and the screen reads the log again. Every change
 * counts up {@link #version}, which the screens look at to know when to read it again. Server thread only.
 */
public final class PlayerLogs extends SavedData {

	public static final String SAVE_PREFIX = "radiocraft_log_";

	private Logbook log = new Logbook(Logbook.PLAYER_MAX_ENTRIES);
	/** Contacts logged by themselves since the player last looked at the log. */
	private int unseen;
	private int version;

	private PlayerLogs() {}

	private static SavedData.Factory<PlayerLogs> factory() {
		return new SavedData.Factory<>(PlayerLogs::new, PlayerLogs::load, null);
	}

	/** {@code player}'s log (made empty the first time). */
	public static PlayerLogs of(MinecraftServer server, UUID player) {
		return server.overworld().getDataStorage().computeIfAbsent(factory(), SAVE_PREFIX + player);
	}

	/** The log, to read (do not change it: use the methods here). */
	public Logbook log() {
		return log;
	}

	/** Counts up at every change, so an open screen knows to read the log again. Not saved. */
	public int version() {
		return version;
	}

	public int unseen() {
		return unseen;
	}

	/** The player looked at the log: no contacts are new to them now. */
	public void seen() {
		if(unseen != 0) {
			unseen = 0;
			setDirty();
		}
	}

	/** Logs {@code entry} as the server or a program does ({@link Logbook#log}: one contact is one line). */
	public Logbook.Logged log(Logbook.Entry entry, boolean countUnseen) {
		Logbook.Logged done = log.log(entry);
		if(done == Logbook.Logged.ADDED && countUnseen)
			unseen++;
		if(done == Logbook.Logged.ADDED || done == Logbook.Logged.MERGED)
			changed();
		return done;
	}

	/** Adds a contact written by hand: never verified, its VOTA references only from the server. False if full. */
	public boolean addByHand(Logbook.Entry entry) {
		if(!log.add(byHand(entry, null)))
			return false;
		changed();
		return true;
	}

	/** Replaces contact {@code index}, if it is still {@code old}, with {@code edited} as typed. False if it changed. */
	public boolean edit(int index, Logbook.Entry old, Logbook.Entry edited) {
		if(index < 0 || index >= log.size() || !log.get(index).equals(old))
			return false;
		log.set(index, byHand(edited, old));
		changed();
		return true;
	}

	/** Deletes contact {@code index}, if it is still {@code old}. */
	public boolean remove(int index, Logbook.Entry old) {
		if(index < 0 || index >= log.size() || !log.get(index).equals(old))
			return false;
		log.remove(index);
		changed();
		return true;
	}

	/** Marks contact {@code index} (still {@code old}) as having had a QSL card sent. */
	public boolean markQslSent(int index, Logbook.Entry old) {
		if(index < 0 || index >= log.size() || !log.get(index).equals(old))
			return false;
		if(!old.qslSent()) {
			log.set(index, old.withFlags(old.flags() | Logbook.QSL_SENT));
			changed();
		}
		return true;
	}

	/** Empties the log (GameTests, and an operator starting a player afresh). */
	public void clear() {
		log = new Logbook(Logbook.PLAYER_MAX_ENTRIES);
		unseen = 0;
		changed();
	}

	/** Index of the contact equal to {@code entry}, or -1. */
	public int indexOf(Logbook.Entry entry) {
		return log.entries().indexOf(entry);
	}

	/** What a hand may set of {@code typed}: an edit of {@code old} keeps what the server put in ({@link Logbook.Entry#editedTo}). */
	static Logbook.Entry byHand(Logbook.Entry typed, @Nullable Logbook.Entry old) {
		if(old != null)
			return old.editedTo(typed);
		return new Logbook.Entry(typed.utcMillis(), typed.gameTime(), typed.call(), typed.frequencyMhz(), typed.mode(), typed.rstSent(), typed.rstReceived(),
				typed.notes(), typed.where(), typed.flags() & Logbook.QSL_SENT, "", "");
	}

	private void changed() {
		version++;
		setDirty();
	}

	@Override
	public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
		tag.put("log", log.toTag());
		if(unseen > 0)
			tag.putInt("unseen", unseen);
		return tag;
	}

	private static PlayerLogs load(CompoundTag tag, HolderLookup.Provider registries) {
		PlayerLogs data = new PlayerLogs();
		data.log = Logbook.fromTag(tag.getCompound("log"), Logbook.PLAYER_MAX_ENTRIES);
		data.unseen = tag.getInt("unseen");
		return data;
	}
}
