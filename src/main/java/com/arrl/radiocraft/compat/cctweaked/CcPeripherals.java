package com.arrl.radiocraft.compat.cctweaked;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.blockentities.HeadlessTncBlockEntity;
import com.arrl.radiocraft.common.blockentities.radio.RadioBlockEntity;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import java.util.Map;
import java.util.WeakHashMap;

/** The peripheral capability on RadioCraft's radios and TNCs. Only loaded with CC: Tweaked installed. */
final class CcPeripherals {

	/** One peripheral per block, so a computer's attachment (and the TNC's listener) stays the same object. */
	private static final Map<BlockEntity, IPeripheral> PERIPHERALS = new WeakHashMap<>();

	private CcPeripherals() {
	}

	static void registerCapabilities(RegisterCapabilitiesEvent event) {
		// Every RadioCraft block entity: the provider answers for the radios and the TNC, null for the rest.
		BuiltInRegistries.BLOCK_ENTITY_TYPE.entrySet().stream()
				.filter(entry -> entry.getKey().location().getNamespace().equals(Radiocraft.MOD_ID))
				.forEach(entry -> event.registerBlockEntity(PeripheralCapability.get(), entry.getValue(), (be, side) -> peripheral(be)));
	}

	/** The peripheral for {@code be}, or null if it is none (or the integration is switched off). */
	static IPeripheral peripheral(BlockEntity be) {
		if(!CcCompat.active() || be.getLevel() == null || be.getLevel().isClientSide)
			return null;
		synchronized(PERIPHERALS) {
			if(be instanceof HeadlessTncBlockEntity tnc)
				return PERIPHERALS.computeIfAbsent(be, b -> new TncPeripheral(tnc));
			if(be instanceof RadioBlockEntity radio)
				return PERIPHERALS.computeIfAbsent(be, b -> new RadioPeripheral(radio));
		}
		return null;
	}
}
