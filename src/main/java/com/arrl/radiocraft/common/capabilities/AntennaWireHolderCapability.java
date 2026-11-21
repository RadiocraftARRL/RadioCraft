package com.arrl.radiocraft.common.capabilities;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.api.capabilities.IAntennaWireHolderCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where each player started the antenna wire they are holding. With its dimension (2026-11-21), and forgotten when they
 * log out, change dimension or the server stops: else a wire started in one world was "ended" in another, making
 * nothing, on the next click.
 */
@EventBusSubscriber(modid = Radiocraft.MOD_ID)
public class AntennaWireHolderCapability implements IAntennaWireHolderCapability {

	private static final Map<UUID, GlobalPos> HELD = new ConcurrentHashMap<>();

	@Override
	public BlockPos getHeldPos(Player player) {
		GlobalPos held = HELD.get(player.getUUID());
		return held != null && held.dimension() == player.level().dimension() ? held.pos() : null;
	}

	@Override
	public void setHeldPos(Player player, BlockPos pos) {
		if(player == null)
			return;
		if(pos == null)
			HELD.remove(player.getUUID());
		else
			HELD.put(player.getUUID(), GlobalPos.of(player.level().dimension(), pos.immutable()));
	}

	@SubscribeEvent
	public static void loggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
		HELD.remove(event.getEntity().getUUID());
	}

	@SubscribeEvent
	public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
		HELD.remove(event.getEntity().getUUID());
	}

	@SubscribeEvent
	public static void serverStopped(ServerStoppedEvent event) {
		HELD.clear();
	}
}
