package com.arrl.radiocraft.common.blockentities;

import com.arrl.radiocraft.api.benetworks.BENetworkObject;
import com.arrl.radiocraft.api.benetworks.INetworkObjectProvider;
import com.arrl.radiocraft.common.be_networks.network_objects.ChargeControllerNetworkObject;
import com.arrl.radiocraft.common.blocks.power.ChargeControllerBlock;
import com.arrl.radiocraft.common.init.RadiocraftBlockEntities;
import com.arrl.radiocraft.common.menus.ChargeControllerMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ChargeControllerBlockEntity extends BlockEntity implements ITogglableBE, INetworkObjectProvider, MenuProvider {

	/**
	 * A small battery left in the old battery slot (removed 2026-11-21: it never charged anything), dropped on top of
	 * the controller the first time it ticks, so no one loses it.
	 */
	private ItemStack oldBattery = ItemStack.EMPTY;

	/** What the screen shows, changing constantly: 0 the power through it this tick, 1 the battery bank's charge. */
	private final ContainerData fields = new ContainerData() {
		@Override
		public int get(int index) {
			if(!(getNetworkObject(level, worldPosition) instanceof ChargeControllerNetworkObject networkObject))
				return index == 1 ? -1 : 0;
			return switch(index) {
				case 0 -> networkObject.getLastPowerTick();
				case 1 -> bankPercent(networkObject);
				default -> 0;
			};
		}

		@Override
		public void set(int index, int value) {
			// No set behaviour, because the client is never able to change this value anyway. Send a packet instead.
		}

		@Override
		public int getCount() {
			return 2;
		}
	};

	/** How full the batteries on the controller's power wire are, 0..100 of what they hold together; -1 with none. */
	public static int bankPercent(ChargeControllerNetworkObject controller) {
		long stored = 0L, capacity = 0L;
		java.util.Set<BENetworkObject> seen = new java.util.HashSet<>();
		for(com.arrl.radiocraft.api.benetworks.BENetwork network : controller.getNetworks().values()) {
			if(!(network instanceof com.arrl.radiocraft.api.benetworks.PowerBENetwork))
				continue;
			for(BENetworkObject object : network.getNetworkObjects()) {
				if(object instanceof com.arrl.radiocraft.common.be_networks.network_objects.BatteryNetworkObject battery && seen.add(battery)) {
					stored += battery.getStorage().getEnergyStored();
					capacity += battery.getStorage().getMaxEnergyStored();
				}
			}
		}
		return capacity <= 0L ? -1 : (int)Math.min(100L, stored * 100L / capacity);
	}

	public ChargeControllerBlockEntity(BlockPos pos, BlockState state) {
		super(RadiocraftBlockEntities.CHARGE_CONTROLLER.get(), pos, state);
	}

	public static <T extends BlockEntity> void tick(Level level, BlockPos pos, BlockState state, T t) {
		if(!level.isClientSide && t instanceof ChargeControllerBlockEntity be && !be.oldBattery.isEmpty()) {
			net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, be.oldBattery);
			be.oldBattery = ItemStack.EMPTY;
			be.setChanged();
		}
	}

	@Override
	public void toggle() {
        assert level != null;
        if(!level.isClientSide) {
			// Unlike other power BEs, the charge controller is the one in control of power as it never gets turned
			// off automatically.
			BlockState state = level.getBlockState(worldPosition);
			boolean isEnabled = state.getValue(ChargeControllerBlock.POWERED);

			if(getNetworkObject(level, worldPosition) instanceof ChargeControllerNetworkObject networkObject)
				networkObject.isEnabled = !isEnabled;

			level.setBlockAndUpdate(worldPosition, state.setValue(ChargeControllerBlock.POWERED, !isEnabled));
		}
	}

	public boolean getPoweredOn() {
		return level != null && level.getBlockState(worldPosition).getValue(ChargeControllerBlock.POWERED);
	}

	@Override
	public @NotNull Component getDisplayName() {
		return Component.translatable("container.charge_controller");
	}

	@Nullable
	@Override
	public AbstractContainerMenu createMenu(int id, @NotNull Inventory playerInventory, @NotNull Player player) {
		return new ChargeControllerMenu(id, playerInventory, this, fields);
	}

	@Override
	protected void loadAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
		super.loadAdditional(pTag, pRegistries);
		if(pTag.contains("inventory")) { // Saved before 2026-11-21, with the battery slot.
			ItemStackHandler old = new ItemStackHandler(1);
			old.deserializeNBT(pRegistries, pTag.getCompound("inventory"));
			oldBattery = old.getStackInSlot(0);
		}
	}

	@Override
	protected void saveAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
		super.saveAdditional(pTag, pRegistries);
		if(!oldBattery.isEmpty()) { // Not dropped yet: kept the old way until it is.
			ItemStackHandler old = new ItemStackHandler(1);
			old.setStackInSlot(0, oldBattery);
			pTag.put("inventory", old.serializeNBT(pRegistries));
		}
	}

	@Override
	public BENetworkObject createNetworkObject() {
        assert level != null;
        return new ChargeControllerNetworkObject(level, worldPosition, level.getBlockState(worldPosition).getValue(ChargeControllerBlock.POWERED));
	}

	@Override
	public void onLoad() {
		super.onLoad();
        assert level != null;
        if(!level.isClientSide())
			getNetworkObject(level, worldPosition); // This forces the network object to get initialised.
	}

}

