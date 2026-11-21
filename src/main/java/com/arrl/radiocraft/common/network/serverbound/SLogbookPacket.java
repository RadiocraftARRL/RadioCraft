package com.arrl.radiocraft.common.network.serverbound;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.computer.Logbook;
import com.arrl.radiocraft.common.computer.apps.LogbookHandler;
import com.arrl.radiocraft.common.init.RadiocraftItems;
import com.arrl.radiocraft.common.items.LogbookItem;
import com.arrl.radiocraft.common.logbook.AutoLog;
import com.arrl.radiocraft.common.logbook.LogOwner;
import com.arrl.radiocraft.common.logbook.PlayerLogs;
import com.arrl.radiocraft.common.logbook.Vota;
import com.arrl.radiocraft.common.network.clientbound.CLogbookPacket;
import com.arrl.radiocraft.common.qsl.QslCard;
import com.arrl.radiocraft.common.qsl.QslCards;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What a player does in the Logbook in their hand (2026-11-21): turn to a page, add a contact by hand, edit or delete
 * one, or write a QSL card for one. Only the book's owner may write in it. An edit names the contact as it was
 * ({@code old}), so it never changes the wrong line ({@link PlayerLogs}). Each answer is the page again
 * ({@link CLogbookPacket}), with what happened.
 *
 * @param action {@link #PAGE}, {@link #ADD}, {@link #EDIT}, {@link #REMOVE} or {@link #QSL}
 * @param page   the page shown (0: the newest contacts)
 * @param index  the contact's place in the log (oldest first)
 */
public record SLogbookPacket(boolean offHand, int action, int page, int index, CompoundTag old, CompoundTag entry) implements CustomPacketPayload {

	public static final int PAGE = 0, ADD = 1, EDIT = 2, REMOVE = 3, QSL = 4;
	/** Contacts on a page of the book. */
	public static final int ROWS = 12;

	public static final CustomPacketPayload.Type<SLogbookPacket> TYPE = new CustomPacketPayload.Type<>(Radiocraft.id("s_logbook"));

	public static final StreamCodec<ByteBuf, SLogbookPacket> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, SLogbookPacket::offHand,
			ByteBufCodecs.VAR_INT, SLogbookPacket::action,
			ByteBufCodecs.VAR_INT, SLogbookPacket::page,
			ByteBufCodecs.VAR_INT, SLogbookPacket::index,
			ByteBufCodecs.COMPOUND_TAG, SLogbookPacket::old,
			ByteBufCodecs.COMPOUND_TAG, SLogbookPacket::entry,
			SLogbookPacket::new
	);

	@Override
	public @NotNull Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public void handle(IPayloadContext context) {
		context.enqueueWork(() -> {
			if(context.player() instanceof ServerPlayer player) {
				InteractionHand hand = offHand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
				String message = apply(player, hand, action, index, Logbook.Entry.fromTag(old), Logbook.Entry.fromTag(entry));
				sendPage(player, hand, action == ADD ? 0 : page, message == null ? "" : message);
			}
		});
	}

	/** Does {@code action} in the book in {@code hand}; null if nothing to say, else a message key (logbook.screen.*). */
	@Nullable
	public static String apply(ServerPlayer player, InteractionHand hand, int action, int index, Logbook.Entry old, Logbook.Entry entry) {
		LogOwner owner = owner(player, hand);
		if(owner == null || action == PAGE)
			return null;
		if(!owner.id().equals(player.getUUID()))
			return "not_yours";
		PlayerLogs log = PlayerLogs.of(player.server, owner.id());
		return switch(action) {
			case ADD -> log.addByHand(entry) ? "added" : "full";
			case EDIT -> log.edit(index, old, entry) ? "saved" : "changed";
			case REMOVE -> log.remove(index, old) ? "deleted" : "changed";
			case QSL -> writeQsl(player, log, index, old);
			default -> null;
		};
	}

	/**
	 * Writes a QSL card for contact {@code index} (still {@code old}) on a blank card the player carries (a hand-written
	 * one first): to, band, frequency, mode, the report and the contact's date and time, not signed; marks it QSL sent.
	 */
	private static String writeQsl(ServerPlayer player, PlayerLogs log, int index, Logbook.Entry old) {
		if(index < 0 || index >= log.log().size() || !log.log().get(index).equals(old))
			return "changed";
		ItemStack blank = null;
		for(ItemStack stack : player.getInventory().items) {
			QslCard card = QslCards.card(stack);
			if(card != null && card.blank() && (blank == null || card.design().handwritten()))
				blank = stack;
		}
		if(blank == null)
			return "no_card";
		QslCard card = LogbookHandler.filled(QslCards.card(blank), old, AutoLog.call(player.server, player.getUUID()));
		blank.shrink(1);
		ItemStack written = QslCards.stack(card, 1);
		if(!player.getInventory().add(written))
			player.drop(written, false);
		log.markQslSent(index, old);
		return "qsl_written";
	}

	/** The owner of the Logbook in {@code player}'s {@code hand}, or null if it is not one (or nobody opened it). */
	@Nullable
	static LogOwner owner(ServerPlayer player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		return stack.is(RadiocraftItems.LOGBOOK.get()) ? LogbookItem.owner(stack) : null;
	}

	/** Sends page {@code page} of the book in {@code hand} (newest contacts on page 0), and {@code message}. */
	public static void sendPage(ServerPlayer player, InteractionHand hand, int page, String message) {
		LogOwner owner = owner(player, hand);
		if(owner == null)
			return;
		PlayerLogs logs = PlayerLogs.of(player.server, owner.id());
		Logbook log = logs.log();
		boolean editable = owner.id().equals(player.getUUID());
		int total = log.size(), pages = Math.max(1, (total + ROWS - 1) / ROWS);
		int shown = Math.max(0, Math.min(pages - 1, page));
		ListTag rows = new ListTag();
		for(int i = total - 1 - shown * ROWS, n = 0; i >= 0 && n < ROWS; i--, n++) {
			CompoundTag row = log.get(i).toTag();
			row.putInt("i", i);
			rows.add(row);
		}
		CompoundTag data = new CompoundTag();
		data.putString("owner", owner.name());
		data.putBoolean("editable", editable);
		data.putBoolean("offHand", hand == InteractionHand.OFF_HAND);
		data.putInt("page", shown);
		data.putInt("pages", pages);
		data.putInt("total", total);
		data.putInt("capacity", log.capacity());
		data.putInt("version", logs.version());
		data.putString("ref", Vota.refAt(player.serverLevel(), player.blockPosition()));
		data.putString("message", message);
		if(editable) {
			data.putInt("unseen", logs.unseen());
			logs.seen();
		}
		data.put("rows", rows);
		PacketDistributor.sendToPlayer(player, new CLogbookPacket(data));
	}

	public static void send(InteractionHand hand, int action, int page, int index, @Nullable Logbook.Entry old, @Nullable Logbook.Entry entry) {
		PacketDistributor.sendToServer(new SLogbookPacket(hand == InteractionHand.OFF_HAND, action, page, index, old == null ? new CompoundTag() : old.toTag(),
				entry == null ? new CompoundTag() : entry.toTag()));
	}
}
