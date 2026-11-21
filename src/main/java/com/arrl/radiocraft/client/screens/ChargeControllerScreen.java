package com.arrl.radiocraft.client.screens;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.client.screens.widgets.ToggleButton;
import com.arrl.radiocraft.common.menus.ChargeControllerMenu;
import com.arrl.radiocraft.common.network.serverbound.SChargeControllerTogglePacket;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * The charge controller's panel (2026-11-21: no battery slot or inventory any more). Left, its status lights: nothing
 * going out, charging the batteries, power going out. Middle, four LEDs for the charge of the batteries on its wire, a
 * quarter each, the top one blinking while they charge, and a readout of the power through it. Right, its switch.
 */
public class ChargeControllerScreen extends AbstractContainerScreen<ChargeControllerMenu> {

	private static final ResourceLocation TEXTURE = Radiocraft.id("textures/gui/charge_controller.png");
	private static final ResourceLocation WIDGETS = Radiocraft.id("textures/gui/charge_controller_widgets.png");

	private static final int LIGHT_SIZE = 19;
	private static final int LIGHT_X = 21;
	private static final int[] LIGHT_Y = { 25, 48, 71 }; // Red, yellow, green
	private static final int LIGHT_U = 176;
	private static final int[] LIGHT_V = { 0, 19, 38 }; // Red, yellow, green

	private static final int LED_SIZE = 11;
	private static final int[] LED_X = { 68, 82, 96, 110 };
	private static final int LED_Y = 41;
	private static final int LED_V = 160;
	private static final int[] LED_U = { 176, 187, 198, 198 }; // Red, amber, green, green
	private static final int BLINK_MS = 500;

	private static final int READOUT_X = 68;
	private static final int READOUT_Y = 76;
	private static final int READOUT_WIDTH = 53;
	private static final int READOUT_HEIGHT = 27;
	private static final int READOUT_COLOUR = 0xFF7CF07C;

	public ChargeControllerScreen(ChargeControllerMenu menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title);
		this.imageWidth = 176;
		this.imageHeight = 118;
	}

	@Override
	protected void init() {
		super.init();
		addRenderableWidget(new ToggleButton(menu.blockEntity.getPoweredOn(), leftPos + 138, topPos + 19, 27, 82, 0, 0, WIDGETS, 256, 256,
				button -> SChargeControllerTogglePacket.send(menu.blockEntity.getBlockPos())));
	}

	private boolean charging() {
		int bank = menu.getBankPercent();
		return menu.blockEntity.getPoweredOn() && menu.getPowerTick() > 0 && bank >= 0 && bank < 100;
	}

	@Override
	protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
		boolean on = menu.blockEntity.getPoweredOn();
		if(on) {
			int light = menu.getPowerTick() == 0 ? 0 : 2;
			graphics.blit(TEXTURE, leftPos + LIGHT_X, topPos + LIGHT_Y[light], LIGHT_U, LIGHT_V[light], LIGHT_SIZE, LIGHT_SIZE);
			if(charging())
				graphics.blit(TEXTURE, leftPos + LIGHT_X, topPos + LIGHT_Y[1], LIGHT_U, LIGHT_V[1], LIGHT_SIZE, LIGHT_SIZE);
		}
		// The LEDs run off the batteries, so they show their charge with the switch off too.
		int lit = ChargeControllerMenu.litLeds(menu.getBankPercent());
		boolean blinkOff = charging() && (Util.getMillis() / BLINK_MS) % 2L == 0L;
		for(int i = 0; i < lit; i++) {
			if(i == lit - 1 && blinkOff)
				continue; // Charging: the top one blinks.
			graphics.blit(TEXTURE, leftPos + LED_X[i], topPos + LED_Y, LED_U[i], LED_V, LED_SIZE, LED_SIZE);
		}
		if(on) {
			drawCentred(graphics, menu.getPowerTick() + " FE/t", READOUT_Y + 5);
			int bank = menu.getBankPercent();
			drawCentred(graphics, bank < 0 ? "NO BATT" : bank + "%", READOUT_Y + 15);
		}
	}

	private void drawCentred(GuiGraphics graphics, String text, int y) {
		graphics.drawString(font, text, leftPos + READOUT_X + (READOUT_WIDTH - font.width(text)) / 2, topPos + y, READOUT_COLOUR, false);
	}

	@Override
	public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		Component tip = null;
		if(hovering(READOUT_X, READOUT_Y, READOUT_WIDTH, READOUT_HEIGHT, mouseX, mouseY))
			tip = Component.translatable(Radiocraft.translationKey("screen", "chargecontroller.power"), menu.getPowerTick());
		else if(hovering(LED_X[0], LED_Y, LED_X[3] + LED_SIZE - LED_X[0], LED_SIZE, mouseX, mouseY))
			tip = menu.getBankPercent() < 0 ? Component.translatable(Radiocraft.translationKey("screen", "chargecontroller.no_bank"))
					: Component.translatable(Radiocraft.translationKey("screen", "chargecontroller.bank"), menu.getBankPercent());
		else if(hovering(LIGHT_X, LIGHT_Y[0], LIGHT_SIZE, LIGHT_SIZE, mouseX, mouseY))
			tip = Component.translatable(Radiocraft.translationKey("screen", "chargecontroller.no_output"));
		else if(hovering(LIGHT_X, LIGHT_Y[1], LIGHT_SIZE, LIGHT_SIZE, mouseX, mouseY))
			tip = Component.translatable(Radiocraft.translationKey("screen", "chargecontroller.charging"));
		else if(hovering(LIGHT_X, LIGHT_Y[2], LIGHT_SIZE, LIGHT_SIZE, mouseX, mouseY))
			tip = Component.translatable(Radiocraft.translationKey("screen", "chargecontroller.output"));
		if(tip != null)
			graphics.renderTooltip(font, tip, mouseX, mouseY);
	}

	@Override
	protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
		// The panel says it all: no title or inventory label.
	}

	private boolean hovering(int x, int y, int width, int height, double mouseX, double mouseY) {
		mouseX -= leftPos;
		mouseY -= topPos;
		return mouseX >= x - 1 && mouseX < x + width + 1 && mouseY >= y - 1 && mouseY < y + height + 1;
	}
}
