package com.arrl.radiocraft.compat.travelersbackpack;

import com.mojang.datafixers.util.Pair;
import com.tiviacz.travelersbackpack.client.screens.BackpackScreen;
import com.tiviacz.travelersbackpack.client.screens.widgets.UpgradeWidgetBase;
import com.tiviacz.travelersbackpack.client.screens.widgets.WidgetBase;
import com.tiviacz.travelersbackpack.inventory.BackpackWrapper;
import com.tiviacz.travelersbackpack.inventory.UpgradeManager;
import com.tiviacz.travelersbackpack.inventory.menu.BackpackBaseMenu;
import com.tiviacz.travelersbackpack.inventory.upgrades.Point;
import com.tiviacz.travelersbackpack.inventory.upgrades.UpgradeBase;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;

/**
 * The manpack upgrade inside a backpack. It has no tab of its own (like the lantern upgrade): the radio is run from its
 * own panel (sneak and use an empty hand while wearing the backpack) and the manpack mic, as the manpack is.
 */
public class ManpackRadioUpgrade extends UpgradeBase<ManpackRadioUpgrade> {

	/** Where the lantern upgrade's icon tab is drawn in the backpack screen's tab sheet; ours looks the same. */
	private static final Point ICON_TAB_UV = new Point(137, 0);

	public ManpackRadioUpgrade(UpgradeManager manager, int dataHolderSlot) {
		super(manager, dataHolderSlot, new Point(24, 24));
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public WidgetBase<BackpackScreen> createWidget(BackpackScreen screen, int x, int y) {
		return new UpgradeWidgetBase<>(screen, this, new Point(screen.getGuiLeft() + x, screen.getGuiTop() + y), ICON_TAB_UV,
				"item.radiocraft.manpack_radio_upgrade");
	}

	@Override
	public boolean hasTab() {
		return false;
	}

	@Override
	public List<Pair<Integer, Integer>> getUpgradeSlotsPosition(int x, int y) {
		return List.of();
	}

	@Override
	public List<? extends Slot> getUpgradeSlots(BackpackBaseMenu menu, BackpackWrapper wrapper, int x, int y) {
		return List.of();
	}
}
