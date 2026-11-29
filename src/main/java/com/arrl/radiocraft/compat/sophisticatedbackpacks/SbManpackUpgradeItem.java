package com.arrl.radiocraft.compat.sophisticatedbackpacks;

import com.arrl.radiocraft.common.radio.voice.handheld.ManpackRadio;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;

import java.util.List;
import java.util.function.Consumer;

/**
 * An HF Manpack built into a Sophisticated Backpacks upgrade. In a worn backpack's upgrade slots the backpack is the
 * manpack ({@link ManpackRadio#find}); the stack carries the manpack's own state, as the manpack item does. One a
 * backpack. It has no settings tab: the radio has its own panel.
 */
public class SbManpackUpgradeItem extends UpgradeItemBase<SbManpackUpgradeItem.Wrapper> {

	public static final UpgradeType<Wrapper> TYPE = new UpgradeType<>(Wrapper::new);
	private static final List<IUpgradeItem.UpgradeConflictDefinition> CONFLICTS = List.of(new IUpgradeItem.UpgradeConflictDefinition(
			item -> item instanceof SbManpackUpgradeItem, 0, Component.translatable("item.radiocraft.sophisticated_manpack_radio_upgrade.one_only")));

	public SbManpackUpgradeItem() {
		super(Config.SERVER.maxUpgradesPerStorage);
	}

	@Override
	public UpgradeType<Wrapper> getType() {
		return TYPE;
	}

	@Override
	public List<IUpgradeItem.UpgradeConflictDefinition> getUpgradeConflicts() {
		return CONFLICTS;
	}

	public static class Wrapper extends UpgradeWrapperBase<Wrapper, SbManpackUpgradeItem> {

		protected Wrapper(IStorageWrapper storage, ItemStack upgrade, Consumer<ItemStack> save) {
			super(storage, upgrade, save);
		}

		@Override
		public boolean canBeDisabled() {
			return false;
		}

		@Override
		public boolean hideSettingsTab() {
			return true;
		}
	}
}
