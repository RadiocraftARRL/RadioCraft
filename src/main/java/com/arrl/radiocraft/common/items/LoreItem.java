package com.arrl.radiocraft.common.items;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** An item that does nothing but carry a line of ham radio lore in its tooltip (2026-11-20: the Wouff Hong). */
public class LoreItem extends Item {

	private final String tooltip;

	public LoreItem(Properties properties, String tooltip) {
		super(properties);
		this.tooltip = tooltip;
	}

	@Override
	public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> lines, @NotNull TooltipFlag flag) {
		super.appendHoverText(stack, context, lines, flag);
		lines.add(Component.translatable(tooltip).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
	}
}
