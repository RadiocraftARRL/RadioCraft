package com.arrl.radiocraft.common.commands;

import com.arrl.radiocraft.common.blockentities.RadioInterfaceBlockEntity;
import com.arrl.radiocraft.common.club.Clubs;
import com.arrl.radiocraft.common.radio.Callsigns;
import com.arrl.radiocraft.common.radio.data.TncPacket;
import com.arrl.radiocraft.compat.opac.OpacCompat;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/**
 * Ham clubs, with Open Parties and Claims (2026-11-29):
 * <ul>
 * <li>{@code /radiocraft club}: your party's club callsign and the club log's size;</li>
 * <li>{@code /radiocraft club callsign <CALL>}: the party's owner (or an op) sets the club call;</li>
 * <li>{@code /radiocraft club station [off]}: the radio interface or Headless TNC you look at, in a claim of your
 * party's, sends as the club call (or as you again).</li>
 * </ul>
 */
public final class ClubCommands {

	private static final double REACH = 6.0D;

	public static final LiteralArgumentBuilder<CommandSourceStack> BUILDER = Commands.literal("radiocraft")
			.then(Commands.literal("club")
					.executes(ClubCommands::info)
					.then(Commands.literal("callsign").then(Commands.argument("call", StringArgumentType.word()).executes(ClubCommands::setCallsign)))
					.then(Commands.literal("station").executes(ctx -> station(ctx, true)).then(Commands.literal("off").executes(ctx -> station(ctx, false)))));

	private ClubCommands() {}

	private static OpacCompat.Club club(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
		if(!OpacCompat.active()) {
			ctx.getSource().sendFailure(Component.translatable("commands.radiocraft.club.needs_opac"));
			return null;
		}
		OpacCompat.Club club = OpacCompat.clubOf(player.server, player.getUUID());
		if(club == null)
			ctx.getSource().sendFailure(Component.translatable("commands.radiocraft.club.no_party"));
		return club;
	}

	private static int info(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		OpacCompat.Club club = club(ctx, player);
		if(club == null)
			return 0;
		String call = Clubs.of(player.server).callsign(club.id());
		int contacts = Clubs.log(player.server, club.id()).log().size();
		ctx.getSource().sendSuccess(() -> Component.translatable("commands.radiocraft.club.info", club.name(),
				call.isEmpty() ? Component.translatable("commands.radiocraft.club.no_call") : Component.literal(call), contacts), false);
		return 1;
	}

	private static int setCallsign(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		OpacCompat.Club club = club(ctx, player);
		if(club == null)
			return 0;
		if(!club.owner().equals(player.getUUID()) && !player.hasPermissions(2)) {
			ctx.getSource().sendFailure(Component.translatable("commands.radiocraft.club.owner_only"));
			return 0;
		}
		String call = TncPacket.sanitizeCallsign(StringArgumentType.getString(ctx, "call").toUpperCase(Locale.ROOT));
		if(!Callsigns.isValidPlayerCallsign(call)) {
			ctx.getSource().sendFailure(Component.translatable("commands.radiocraft.club.bad_call", call));
			return 0;
		}
		Clubs.of(player.server).setCallsign(club.id(), call);
		ctx.getSource().sendSuccess(() -> Component.translatable("commands.radiocraft.club.call_set", club.name(), call), true);
		return 1;
	}

	private static int station(CommandContext<CommandSourceStack> ctx, boolean on) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		OpacCompat.Club club = club(ctx, player);
		if(club == null)
			return 0;
		Vec3 eye = player.getEyePosition();
		BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(REACH)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
		BlockPos pos = hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : null;
		if(pos == null || !(player.level().getBlockEntity(pos) instanceof RadioInterfaceBlockEntity station)) {
			ctx.getSource().sendFailure(Component.translatable("commands.radiocraft.club.look_at_station"));
			return 0;
		}
		if(!OpacCompat.inClubClaim(player.serverLevel(), pos, club)) {
			ctx.getSource().sendFailure(Component.translatable("commands.radiocraft.club.not_in_claim", club.name()));
			return 0;
		}
		if(!on) {
			if(!station.claim(player)) {
				ctx.getSource().sendFailure(Component.translatable("commands.radiocraft.club.no_own_call"));
				return 0;
			}
			ctx.getSource().sendSuccess(() -> Component.translatable("commands.radiocraft.club.station_off", station.getCallsign()), false);
			return 1;
		}
		String call = Clubs.of(player.server).callsign(club.id());
		if(call.isEmpty()) {
			ctx.getSource().sendFailure(Component.translatable("commands.radiocraft.club.set_call_first"));
			return 0;
		}
		station.setCallsign(call, "club " + club.name());
		ctx.getSource().sendSuccess(() -> Component.translatable("commands.radiocraft.club.station_on", call), false);
		return 1;
	}
}
