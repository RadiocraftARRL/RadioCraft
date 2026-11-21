package com.arrl.radiocraft.common.network.clientbound;

import com.arrl.radiocraft.Radiocraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

/**
 * A page of the Logbook in the player's hand (2026-11-21, {@link com.arrl.radiocraft.common.network.serverbound.SLogbookPacket#sendPage}):
 * whose log, whether they may write in it, the page and how many there are, its contacts (newest first, each with its
 * place {@code i} in the log), the VOTA village the player is in and what happened. Opens the book, or turns it.
 */
public record CLogbookPacket(CompoundTag data) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<CLogbookPacket> TYPE = new CustomPacketPayload.Type<>(Radiocraft.id("c_logbook"));

	public static final StreamCodec<ByteBuf, CLogbookPacket> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.COMPOUND_TAG, CLogbookPacket::data,
			CLogbookPacket::new
	);

	@Override
	public @NotNull Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handle(final CLogbookPacket packet, final IPayloadContext context) {
		context.enqueueWork(() -> com.arrl.radiocraft.client.screens.LogbookScreen.receive(packet.data()));
	}
}
