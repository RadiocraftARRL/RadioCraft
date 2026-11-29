package com.arrl.radiocraft.common.network.serverbound;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.diagnostics.Diagnostics;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A request from the Diagnostics screen (2026-11-29): {@code checks} (run them again), {@code benchmark} (ten seconds)
 * or {@code serverLog} (an op uploads the server's log). Each at most once every {@link #COOLDOWN_MS} per player.
 */
public record SDiagnosticsPacket(String action) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<SDiagnosticsPacket> TYPE = new CustomPacketPayload.Type<>(Radiocraft.id("s_diagnostics"));

	public static final StreamCodec<ByteBuf, SDiagnosticsPacket> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(32), SDiagnosticsPacket::action,
			SDiagnosticsPacket::new
	);

	private static final long COOLDOWN_MS = 10_000L;
	private static final Map<String, Long> LAST = new ConcurrentHashMap<>();

	@Override
	public @NotNull Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handle(final SDiagnosticsPacket packet, final IPayloadContext context) {
		context.enqueueWork(() -> {
			if(!(context.player() instanceof ServerPlayer player))
				return;
			String key = player.getUUID() + ":" + packet.action();
			long now = System.currentTimeMillis();
			Long last = LAST.get(key);
			if(last != null && now - last < (packet.action().equals("checks") ? 1_000L : COOLDOWN_MS))
				return;
			LAST.put(key, now);
			switch(packet.action()) {
				case "checks" -> Diagnostics.sendChecks(player);
				case "benchmark" -> Diagnostics.startBenchmark(player);
				case "serverLog" -> Diagnostics.uploadServerLog(player);
				default -> { }
			}
		});
	}

	public static void send(String action) {
		PacketDistributor.sendToServer(new SDiagnosticsPacket(action));
	}

}
