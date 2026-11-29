package com.arrl.radiocraft.compat.travelersbackpack;

import com.tiviacz.travelersbackpack.inventory.UpgradeManager;
import com.tiviacz.travelersbackpack.inventory.upgrades.UpgradeBase;
import com.tiviacz.travelersbackpack.items.upgrades.UpgradeItem;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.function.TriFunction;

import java.util.Optional;

/**
 * An HF Manpack built into a Traveler's Backpack upgrade. In a worn backpack's upgrade slot the backpack is the manpack:
 * {@link com.arrl.radiocraft.common.radio.voice.handheld.ManpackRadio#find} finds it there, and the stack carries the
 * manpack's own state (frequency, mode, charge, MARS mod) as the manpack item does.
 */
public class ManpackRadioUpgradeItem extends UpgradeItem {

	public ManpackRadioUpgradeItem(Properties properties) {
		super(properties, "radiocraft_manpack_radio_upgrade"); // Its tooltip: item.travelersbackpack.radiocraft_manpack_radio_upgrade_tooltip.
	}

	@Override
	public boolean hasBlockFunctionality() {
		return false; // A backpack placed as a block is not on anyone's back.
	}

	@Override
	public Class<? extends UpgradeBase<?>> getUpgradeClass() {
		return ManpackRadioUpgrade.class;
	}

	@Override
	public TriFunction<UpgradeManager, Integer, ItemStack, Optional<? extends UpgradeBase<?>>> getUpgrade() {
		return (manager, dataHolderSlot, stack) -> Optional.of(new ManpackRadioUpgrade(manager, dataHolderSlot));
	}
}
