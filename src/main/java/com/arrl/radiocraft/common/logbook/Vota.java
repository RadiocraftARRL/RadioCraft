package com.arrl.radiocraft.common.logbook;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.common.advancements.RadiocraftAdvancements;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Villages on the Air (2026-11-21, maintainer: Parks on the Air, with villages): every village in the world has a
 * reference, {@code VOTA-0042}, given in the order players first come to them and kept with the world (the overworld's
 * {@code radiocraft_vota} data), so every player knows a village by the same one. A station inside a village (within its
 * bounds, give or take {@link #MARGIN} blocks) that makes {@link RadiocraftServerConfig#VOTA_CONTACTS} verified contacts
 * (2 by default) with different stations in one game day <b>activates</b> it; every station that works it is a
 * <b>hunter</b> of it. Each player's activated and hunted villages are kept, for the Awards, the advancements and
 * {@code /radiocraft vota}. A player walking into a village is told its reference on the action bar.
 * <p>
 * The village is found from the chunk's structure references (no search, no chunk loaded: the station is in a loaded
 * chunk). Server thread only.
 */
@EventBusSubscriber(modid = Radiocraft.MOD_ID)
public final class Vota extends SavedData {

	public static final String SAVE_NAME = "radiocraft_vota";
	public static final String PREFIX = "VOTA-";
	/** A station this far outside the village's bounds is still in it (a shack on the hill above). */
	public static final int MARGIN = 16;
	/** How often a player is looked at for walking into a village. */
	public static final int CHECK_TICKS = 40;
	/** Activations for the ten-village advancement. */
	public static final int MANY_VILLAGES = 10;

	private final Map<String, Integer> numbers = new HashMap<>();
	private int next = 1;
	private final Map<UUID, Set<String>> activated = new HashMap<>();
	private final Map<UUID, Set<String>> hunted = new HashMap<>();
	/** Today's contacts towards an activation: activator, reference and game day to the stations worked. Not saved. */
	private final Map<String, Set<UUID>> progress = new HashMap<>();
	/** The village each player was last seen in, for the action bar. Not saved. */
	private static final Map<UUID, String> LAST_SEEN = new HashMap<>();

	private Vota() {}

	private static SavedData.Factory<Vota> factory() {
		return new SavedData.Factory<>(Vota::new, Vota::load, null);
	}

	public static Vota of(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(factory(), SAVE_NAME);
	}

	public static boolean enabled() {
		return RadiocraftServerConfig.VOTA_ENABLED.get();
	}

	/** "VOTA-0042". */
	public static String ref(int number) {
		return PREFIX + String.format(Locale.ROOT, "%04d", number);
	}

	/** The number of a reference, or -1 if it is not one. */
	public static int number(String ref) {
		if(ref == null || !ref.toUpperCase(Locale.ROOT).startsWith(PREFIX))
			return -1;
		try {
			int n = Integer.parseInt(ref.substring(PREFIX.length()));
			return n > 0 ? n : -1;
		}
		catch(NumberFormatException e) {
			return -1;
		}
	}

	// -------------------- WHERE THE VILLAGES ARE --------------------

	/** The village {@code pos} in {@code level} is in, or null: its start, from the chunk's structure references. */
	@Nullable
	public static StructureStart villageAt(ServerLevel level, BlockPos pos) {
		if(!level.hasChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ())))
			return null;
		SectionPos section = SectionPos.of(pos);
		for(Holder<Structure> village : level.registryAccess().registryOrThrow(Registries.STRUCTURE).getTagOrEmpty(StructureTags.VILLAGE))
			for(StructureStart start : level.structureManager().startsForStructure(section, village.value()))
				if(start.isValid() && inside(start.getBoundingBox(), pos.getX(), pos.getZ()))
					return start;
		return null;
	}

	/** Within {@code box}, give or take {@link #MARGIN}, seen from above (a station on a roof or in a cellar is in it). */
	static boolean inside(BoundingBox box, int x, int z) {
		return x >= box.minX() - MARGIN && x <= box.maxX() + MARGIN && z >= box.minZ() - MARGIN && z <= box.maxZ() + MARGIN;
	}

	/** The reference of the village {@code pos} is in (given it now, if nobody had been there), or "" if none. */
	public static String refAt(ServerLevel level, BlockPos pos) {
		if(!enabled())
			return "";
		StructureStart start = villageAt(level, pos);
		if(start == null)
			return "";
		return of(level.getServer()).refOf(level.dimension().location() + "@" + start.getChunkPos().toLong());
	}

	/** The reference for the village keyed {@code key} (its dimension and start chunk), numbered now if new. */
	String refOf(String key) {
		Integer n = numbers.get(key);
		if(n == null) {
			n = next++;
			numbers.put(key, n);
			setDirty();
		}
		return ref(n);
	}

	/** Villages numbered so far. */
	public int known() {
		return numbers.size();
	}

	// -------------------- ACTIVATING AND HUNTING --------------------

	/**
	 * A verified contact between {@code a} (in village {@code refA}, "" if none) and {@code b} (in {@code refB}) on
	 * game day {@code day}: each side in a village counts a contact towards activating it, each side works the other's
	 * village. Grants and tells what it earns; returns true if it activated a village.
	 */
	public boolean contact(MinecraftServer server, UUID a, String refA, UUID b, String refB, long day) {
		boolean any = false;
		if(!refA.isEmpty())
			any |= worked(server, a, refA, b, day);
		if(!refB.isEmpty())
			any |= worked(server, b, refB, a, day);
		return any;
	}

	/** {@code activator}, in {@code ref}, worked {@code hunter}; true if that activated it. */
	private boolean worked(MinecraftServer server, UUID activator, String ref, UUID hunter, long day) {
		if(hunted.computeIfAbsent(hunter, h -> new LinkedHashSet<>()).add(ref)) {
			setDirty();
			RadiocraftAdvancements.grant(server, hunter, RadiocraftAdvancements.VOTA_HUNTER);
		}
		prune(day);
		Set<UUID> worked = progress.computeIfAbsent(activator + "|" + ref + "|" + day, k -> new HashSet<>());
		boolean before = worked.size() >= needed();
		worked.add(hunter);
		if(before || worked.size() < needed())
			return false;
		boolean first = activated.computeIfAbsent(activator, p -> new LinkedHashSet<>()).add(ref);
		setDirty();
		RadiocraftAdvancements.grant(server, activator, RadiocraftAdvancements.VOTA_ACTIVATOR);
		if(activated.get(activator).size() >= MANY_VILLAGES)
			RadiocraftAdvancements.grant(server, activator, RadiocraftAdvancements.VOTA_TEN);
		ServerPlayer player = server.getPlayerList().getPlayer(activator);
		if(player != null)
			player.sendSystemMessage(Component.translatable(first ? "message.radiocraft.vota.activated" : "message.radiocraft.vota.activated_again",
					ref, worked.size()));
		return true;
	}

	/** Contacts an activation needs. */
	public static int needed() {
		return Math.max(1, RadiocraftServerConfig.VOTA_CONTACTS.get());
	}

	/** Drops the progress of earlier days. */
	private void prune(long day) {
		progress.keySet().removeIf(key -> !key.endsWith("|" + day));
	}

	/** The villages {@code player} activated, in order. */
	public Set<String> activated(UUID player) {
		return activated.getOrDefault(player, Set.of());
	}

	/** The villages {@code player} worked from outside them, in order. */
	public Set<String> hunted(UUID player) {
		return hunted.getOrDefault(player, Set.of());
	}

	/** How many stations {@code player} has worked from {@code ref} today. */
	public int today(UUID player, String ref, long day) {
		Set<UUID> worked = progress.get(player + "|" + ref + "|" + day);
		return worked == null ? 0 : worked.size();
	}

	// -------------------- THE ACTION BAR --------------------

	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		if(!(event.getEntity() instanceof ServerPlayer player) || (player.tickCount + player.getId()) % CHECK_TICKS != 0 || !enabled())
			return;
		String ref = refAt(player.serverLevel(), player.blockPosition());
		String was = LAST_SEEN.put(player.getUUID(), ref);
		if(!ref.isEmpty() && !ref.equals(was))
			player.displayClientMessage(Component.translatable("message.radiocraft.vota.entered", ref), true);
	}

	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		LAST_SEEN.clear();
	}

	// -------------------- SAVING --------------------

	@Override
	public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
		CompoundTag villages = new CompoundTag();
		numbers.forEach(villages::putInt);
		tag.put("villages", villages);
		tag.putInt("next", next);
		tag.put("activated", sets(activated));
		tag.put("hunted", sets(hunted));
		return tag;
	}

	private static Vota load(CompoundTag tag, HolderLookup.Provider registries) {
		Vota data = new Vota();
		CompoundTag villages = tag.getCompound("villages");
		for(String key : villages.getAllKeys())
			data.numbers.put(key, villages.getInt(key));
		data.next = Math.max(tag.getInt("next"), data.numbers.values().stream().mapToInt(Integer::intValue).max().orElse(0) + 1);
		read(tag.getCompound("activated"), data.activated);
		read(tag.getCompound("hunted"), data.hunted);
		return data;
	}

	private static CompoundTag sets(Map<UUID, Set<String>> map) {
		CompoundTag out = new CompoundTag();
		for(Map.Entry<UUID, Set<String>> entry : map.entrySet()) {
			ListTag list = new ListTag();
			for(String ref : entry.getValue())
				list.add(StringTag.valueOf(ref));
			out.put(entry.getKey().toString(), list);
		}
		return out;
	}

	private static void read(CompoundTag tag, Map<UUID, Set<String>> into) {
		for(String key : tag.getAllKeys()) {
			try {
				Set<String> refs = new LinkedHashSet<>();
				for(Tag element : tag.getList(key, Tag.TAG_STRING))
					refs.add(element.getAsString());
				into.put(UUID.fromString(key), refs);
			}
			catch(IllegalArgumentException ignored) {
				// Not a player id: skipped.
			}
		}
	}
}
