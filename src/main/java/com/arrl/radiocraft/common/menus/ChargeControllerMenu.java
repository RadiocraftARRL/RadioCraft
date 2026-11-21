package com.arrl.radiocraft.common.menus;

import com.arrl.radiocraft.common.blockentities.ChargeControllerBlockEntity;
import com.arrl.radiocraft.common.init.RadiocraftBlocks;
import com.arrl.radiocraft.common.init.RadiocraftMenuTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public class ChargeControllerMenu extends AbstractContainerMenu {

	public final ChargeControllerBlockEntity blockEntity;
	private final ContainerLevelAccess canInteractWithCallable;
	private final ContainerData data;

    @SuppressWarnings("this-escape")
	public ChargeControllerMenu(int id, Inventory playerInventory, @NotNull ChargeControllerBlockEntity be, ContainerData data) {
		super(RadiocraftMenuTypes.CHARGE_CONTROLLER.get(), id);
		this.blockEntity = be;
		this.canInteractWithCallable = ContainerLevelAccess.create(be.getLevel(), be.getBlockPos());
		this.data = data;
		addDataSlots(this.data);

		// No slots (2026-11-21): the battery slot never charged anything, and the screen is the controller's panel only.
	}

	public ChargeControllerMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
		this(id, playerInventory, MenuUtils.getBlockEntity(playerInventory, data, ChargeControllerBlockEntity.class), new SimpleContainerData(2));
	}

	public int getPowerTick() {
		return data.get(0);
	}

	/** How many of the panel's four LEDs a bank at {@code percent} lights: a quarter each, any charge lighting the first. */
	public static int litLeds(int percent) {
		return percent <= 0 ? 0 : Math.min(4, (percent + 24) / 25);
	}

	/** The battery bank's charge, 0..100; -1 when the controller has no batteries on its wire. */
	public int getBankPercent() {
		return data.get(1);
	}

	@Override
	public boolean stillValid(@NotNull Player player) {
		return stillValid(canInteractWithCallable, player, RadiocraftBlocks.CHARGE_CONTROLLER.get());
	}

	@Override
	public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
		return ItemStack.EMPTY;
	}

}