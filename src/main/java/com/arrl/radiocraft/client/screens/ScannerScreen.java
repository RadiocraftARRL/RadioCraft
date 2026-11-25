package com.arrl.radiocraft.client.screens;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.menus.ScannerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

/**
 * The scanner with its lid up (1.12 step 5; 2026-11-25, the maintainer: laid out like the model, no odd labels): the
 * beige case, the glass under the open lid on the left, the paper and map trays standing at the back, and the front
 * with its print slot, the output tray under it, the green ready lamp and two buttons. Empty slots show a faint
 * picture of what goes in them and say so on hover. Plain fills over the vanilla inventory panel.
 */
public final class ScannerScreen extends AbstractContainerScreen<ScannerMenu> {

	private static final ResourceLocation INVENTORY_TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
	private static final int PANEL_HEIGHT = ScannerMenu.PANEL_HEIGHT;
	// The model's colours (textures/block/scanner.png).
	private static final int CASE = 0xFFC4BDA4, CASE_LIGHT = 0xFFD8D0B8, CASE_DARK = 0xFF8A8670, EDGE = 0xFF6E6A58,
			TRAY = 0xFFA8A48A, PAPER = 0xFFEFEBE0, PAPER_LINE = 0xFFD8D4C4, GLASS = 0xFF2A3A44, GLASS_SHINE = 0xFF3C5060,
			SLOT_BAR = 0xFF242424, LAMP = 0xFF40D840, BUTTON = 0xFF8A8670, SLOT = 0xFF8B8B8B, SLOT_DARK = 0xFF373737,
			SLOT_LIGHT = 0xFFFFFFFF, TEXT = 0xFF404040;

	public ScannerScreen(ScannerMenu menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title);
		imageWidth = 176;
		imageHeight = PANEL_HEIGHT - 1 + 96; // The inventory's slots line up with ScannerMenu.INVENTORY_Y.
		inventoryLabelY = imageHeight - 94;
	}

	@Override
	public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick);
		renderTooltip(g, mouseX, mouseY);
		if(menu.getCarried().isEmpty() && hoveredSlot != null && !hoveredSlot.hasItem()) {
			String key = hint(hoveredSlot);
			if(key != null)
				g.renderTooltip(font, Component.translatable(Radiocraft.translationKey("screen", "scanner." + key)), mouseX, mouseY);
		}
	}

	/** What an empty scanner slot is for (its lang key), or null for the player's own slots. */
	private static String hint(Slot slot) {
		return switch(slot.index) {
			case 0 -> "glass";
			case 1 -> "paper";
			case 2 -> "output";
			case 3 -> "maps";
			default -> null;
		};
	}

	@Override
	protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
		int x = leftPos, y = topPos;
		// The case.
		g.fill(x, y, x + imageWidth, y + PANEL_HEIGHT, EDGE);
		g.fill(x + 1, y + 1, x + imageWidth - 1, y + PANEL_HEIGHT - 1, CASE_LIGHT);
		g.fill(x + 2, y + 2, x + imageWidth - 2, y + PANEL_HEIGHT - 2, CASE);
		// The paper tray standing at the back: sheets showing over its top, the paper and map slots in it.
		g.fill(x + 96, y + 3, x + 168, y + 7, PAPER);
		g.fill(x + 96, y + 5, x + 168, y + 6, PAPER_LINE);
		g.fill(x + 94, y + 7, x + 170, y + 33, CASE_DARK);
		g.fill(x + 95, y + 8, x + 169, y + 32, TRAY);
		g.fill(x + 95, y + 8, x + 169, y + 9, CASE_DARK);
		// The glass under the open lid (the lid's edge and handle along the top).
		g.fill(x + 8, y + 18, x + 84, y + 22, CASE_DARK);
		g.fill(x + 38, y + 19, x + 54, y + 21, EDGE);
		g.fill(x + 8, y + 22, x + 84, y + 86, CASE_LIGHT);
		g.fill(x + 11, y + 25, x + 81, y + 83, GLASS);
		g.fill(x + 13, y + 27, x + 23, y + 28, GLASS_SHINE);
		g.fill(x + 13, y + 27, x + 14, y + 37, GLASS_SHINE);
		// The front: the print slot, the ready lamp and two buttons.
		g.fill(x + 92, y + 38, x + 172, y + 86, CASE_DARK);
		g.fill(x + 93, y + 39, x + 171, y + 85, CASE);
		g.fill(x + 98, y + 44, x + 166, y + 48, SLOT_BAR);
		g.fill(x + 148, y + 77, x + 153, y + 80, LAMP);
		g.fill(x + 156, y + 77, x + 160, y + 80, BUTTON);
		g.fill(x + 162, y + 77, x + 166, y + 80, BUTTON);
		slot(g, ScannerMenu.BED_AT, Items.FILLED_MAP);
		slot(g, ScannerMenu.TRAY_AT, Items.PAPER);
		slot(g, ScannerMenu.MAPS_AT, Items.MAP);
		slot(g, ScannerMenu.OUTPUT_AT, null);
		g.blit(INVENTORY_TEXTURE, x, y + PANEL_HEIGHT - 1, 0, 126, 176, 96);
	}

	/** A slot's frame, and a faint {@code ghost} in it while it is empty. */
	private void slot(GuiGraphics g, int[] at, net.minecraft.world.item.Item ghost) {
		int x = leftPos + at[0] - 1, y = topPos + at[1] - 1;
		g.fill(x, y, x + 18, y + 18, SLOT_DARK);
		g.fill(x + 1, y + 1, x + 18, y + 18, SLOT_LIGHT);
		g.fill(x + 1, y + 1, x + 17, y + 17, SLOT);
		if(ghost == null || slotHasItem(at))
			return;
		g.renderFakeItem(new ItemStack(ghost), x + 1, y + 1);
		g.pose().pushPose();
		g.pose().translate(0.0F, 0.0F, 250.0F); // Over the item.
		g.fill(x + 1, y + 1, x + 17, y + 17, 0xAA8B8B8B);
		g.pose().popPose();
	}

	private boolean slotHasItem(int[] at) {
		for(int i = 0; i < 4; i++) {
			Slot s = menu.slots.get(i);
			if(s.x == at[0] && s.y == at[1])
				return s.hasItem();
		}
		return false;
	}

	@Override
	protected void renderLabels(@NotNull GuiGraphics g, int mouseX, int mouseY) {
		g.drawString(font, title, 8, 6, TEXT, false);
		g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, false);
	}
}
