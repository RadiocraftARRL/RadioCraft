package com.arrl.radiocraft.common.network.clientbound;

import com.arrl.radiocraft.Radiocraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

/**
 * Diagnostics from the server (2026-11-29): its checks ({@code kind} "checks", which opens the screen), a finished
 * benchmark ("benchmark") or the server log's upload ("serverLog"). See {@code common/diagnostics/Diagnostics}.
 */
public record CDiagnosticsPacket(CompoundTag data) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<CDiagnosticsPacket> TYPE = new CustomPacketPayload.Type<>(Radiocraft.id("c_diagnostics"));

	public static final StreamCodec<ByteBuf, CDiagnosticsPacket> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.COMPOUND_TAG, CDiagnosticsPacket::data,
			CDiagnosticsPacket::new
	);

	@Override
	public @NotNull Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handle(final CDiagnosticsPacket packet, final IPayloadContext context) {
		context.enqueueWork(() -> com.arrl.radiocraft.client.screens.DiagnosticsScreen.receive(packet.data()));
	}

	public static void send(ServerPlayer player, CompoundTag data) {
		PacketDistributor.sendToPlayer(player, new CDiagnosticsPacket(data));
	}
}
