package com.arrl.radiocraft.common.commands;

import com.arrl.radiocraft.common.logbook.Vota;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;

/**
 * {@code /radiocraft vota} (2026-11-21): the village you are in and how near today's activation is, and how many
 * villages you have activated and hunted; {@code /radiocraft vota list} names them. Any player.
 */
public final class VotaCommands {

	public static final LiteralArgumentBuilder<CommandSourceStack> BUILDER = Commands.literal("radiocraft")
			.then(Commands.literal("vota")
					.executes(ctx -> status(ctx, false))
					.then(Commands.literal("list").executes(ctx -> status(ctx, true))));

	private VotaCommands() {}

	private static int status(CommandContext<CommandSourceStack> ctx, boolean list) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		if(!Vota.enabled()) {
			ctx.getSource().sendFailure(Component.translatable("commands.radiocraft.vota.off"));
			return 0;
		}
		Vota vota = Vota.of(player.server);
		String ref = Vota.refAt(player.serverLevel(), player.blockPosition());
		long day = player.server.overworld().getDayTime() / 24000L;
		ctx.getSource().sendSuccess(() -> ref.isEmpty() ? Component.translatable("commands.radiocraft.vota.not_here")
				: Component.translatable("commands.radiocraft.vota.here", ref, vota.today(player.getUUID(), ref, day), Vota.needed()), false);
		Set<String> activated = vota.activated(player.getUUID()), hunted = vota.hunted(player.getUUID());
		ctx.getSource().sendSuccess(() -> Component.translatable("commands.radiocraft.vota.summary", activated.size(), hunted.size(), vota.known()), false);
		if(list) {
			ctx.getSource().sendSuccess(() -> Component.translatable("commands.radiocraft.vota.activated", names(activated)), false);
			ctx.getSource().sendSuccess(() -> Component.translatable("commands.radiocraft.vota.hunted", names(hunted)), false);
		}
		return 1;
	}

	private static Component names(Set<String> refs) {
		return refs.isEmpty() ? Component.translatable("commands.radiocraft.vota.none") : Component.literal(String.join(", ", refs));
	}
}
