package com.arrl.radiocraft.compat.opac;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;
import xaero.pac.common.claims.player.api.IPlayerChunkClaimAPI;
import xaero.pac.common.server.api.OpenPACServerAPI;
import xaero.pac.common.server.parties.party.api.IServerPartyAPI;

import java.util.UUID;

/** The part of {@link OpacCompat} that uses Open Parties and Claims' API: only loaded with it installed. */
final class OpacIntegration {

	private OpacIntegration() {
	}

	@Nullable
	static OpacCompat.Club clubOf(MinecraftServer server, UUID player) {
		IServerPartyAPI party = OpenPACServerAPI.get(server).getPartyManager().getPartyByMember(player);
		if(party == null)
			return null;
		return new OpacCompat.Club(party.getId(), party.getDefaultName(), party.getOwner().getUUID());
	}

	@Nullable
	static UUID claimOwner(ServerLevel level, BlockPos pos) {
		IPlayerChunkClaimAPI claim = OpenPACServerAPI.get(level.getServer()).getServerClaimsManager().get(level.dimension().location(), pos);
		return claim == null ? null : claim.getPlayerId();
	}
}
