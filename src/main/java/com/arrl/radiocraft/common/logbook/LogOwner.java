package com.arrl.radiocraft.common.logbook;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.UUID;

/**
 * Whose log a Logbook shows (2026-11-21): the player who first opened it, and their name as it was then (for the
 * cover and the tooltip). The log itself is the server's ({@link PlayerLogs}), never on the item.
 */
public record LogOwner(UUID id, String name) {

	public static final Codec<LogOwner> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			UUIDUtil.CODEC.fieldOf("id").forGetter(LogOwner::id),
			Codec.STRING.fieldOf("name").forGetter(LogOwner::name)
	).apply(instance, LogOwner::new));

	public static final StreamCodec<ByteBuf, LogOwner> STREAM_CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, LogOwner::id,
			ByteBufCodecs.STRING_UTF8, LogOwner::name,
			LogOwner::new
	);
}
