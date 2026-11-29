package com.arrl.radiocraft.common.commands;

import com.arrl.radiocraft.common.diagnostics.Diagnostics;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/** {@code /radiocraft diagnose}: opens RadioCraft Diagnostics for the player who runs it (any player, 2026-11-29). */
public final class DiagnosticsCommands {

	public static final LiteralArgumentBuilder<CommandSourceStack> BUILDER = Commands.literal("radiocraft")
			.then(Commands.literal("diagnose").executes(ctx -> {
				ServerPlayer player = ctx.getSource().getPlayerOrException();
				Diagnostics.sendChecks(player);
				return 1;
			}));

	private DiagnosticsCommands() {}
}
