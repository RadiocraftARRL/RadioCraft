package com.arrl.radiocraft.common.items;

import com.arrl.radiocraft.common.init.RadiocraftDataComponent;
import com.arrl.radiocraft.common.logbook.LogOwner;
import com.arrl.radiocraft.common.network.serverbound.SLogbookPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A Logbook (2026-11-21, maintainer: a physical logbook players can look at that syncs with the rest): a window on its
 * owner's own log ({@link com.arrl.radiocraft.common.logbook.PlayerLogs}), the same one the computer's LOGBOOK program
 * shows and verified contacts go in by themselves. It belongs to whoever first opens it ({@link LogOwner}); anyone
 * else holding it can page through it but not write in it, as with showing someone a paper log. Losing it loses
 * nothing: a new book shows the same log. Right click to open it (client: {@code client.screens.LogbookScreen}); a
 * player carrying one hears each contact go in.
 */
public class LogbookItem extends Item {

	public LogbookItem(Properties properties) {
		super(properties);
	}

	@Override
	public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if(player instanceof ServerPlayer server) {
			if(stack.get(RadiocraftDataComponent.LOG_OWNER.get()) == null)
				stack.set(RadiocraftDataComponent.LOG_OWNER.get(), new LogOwner(player.getUUID(), player.getGameProfile().getName()));
			SLogbookPacket.sendPage(server, hand, 0, "");
		}
		player.playSound(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 0.6F, 1.0F);
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	/** Whose log {@code stack} shows, or null before anyone opened it. */
	public static LogOwner owner(ItemStack stack) {
		return stack.get(RadiocraftDataComponent.LOG_OWNER.get());
	}

	@Override
	public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		LogOwner owner = owner(stack);
		tooltip.add(owner == null ? Component.translatable("tooltip.radiocraft.logbook.blank").withStyle(ChatFormatting.GRAY)
				: Component.translatable("tooltip.radiocraft.logbook.owner", owner.name()).withStyle(ChatFormatting.GRAY));
	}
}
