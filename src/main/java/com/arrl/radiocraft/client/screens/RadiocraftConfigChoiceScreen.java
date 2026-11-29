package com.arrl.radiocraft.client.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/**
 * What the Mods list's Config button opens for RadioCraft (2026-11-29): its settings, or Diagnostics (this game's
 * checks; in a world, /radiocraft diagnose adds the server's).
 */
public class RadiocraftConfigChoiceScreen extends Screen {

	private final Screen parent;
	private final Supplier<Screen> settings;

	public RadiocraftConfigChoiceScreen(Screen parent, Supplier<Screen> settings) {
		super(Component.literal("RadioCraft"));
		this.parent = parent;
		this.settings = settings;
	}

	@Override
	protected void init() {
		int x = width / 2 - 100, y = height / 2 - 34;
		addRenderableWidget(Button.builder(Component.translatable("screen.radiocraft.diagnostics.settings"), b -> minecraft.setScreen(settings.get()))
				.bounds(x, y, 200, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("screen.radiocraft.diagnostics.title"), b -> minecraft.setScreen(DiagnosticsScreen.clientOnly(this)))
				.bounds(x, y + 24, 200, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> onClose()).bounds(x, y + 56, 200, 20).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, title, width / 2, height / 2 - 60, 0xFFFFFF);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
