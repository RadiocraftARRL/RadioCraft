package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.common.club.Clubs;
import com.arrl.radiocraft.common.computer.Logbook;
import com.arrl.radiocraft.compat.opac.OpacCompat;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import xaero.pac.common.server.api.OpenPACServerAPI;

import java.util.UUID;

/** The parts of {@link IntegrationGameTests} that use Open Parties and Claims: only loaded with it installed. */
final class OpacTestSupport {

	private OpacTestSupport() {
	}

	static void clubs(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		OpenPACServerAPI api = OpenPACServerAPI.get(server);
		GameProfile owner = new GameProfile(UUID.randomUUID(), "clubowner");
		var party = api.getPartyManager().createPartyForOwner(owner);
		helper.assertTrue(party != null, "could not make a party");
		ResourceLocation dimension = helper.getLevel().dimension().location();
		BlockPos inside = helper.absolutePos(new BlockPos(1, 2, 1));
		ChunkPos chunk = new ChunkPos(inside);
		boolean saved = RadiocraftServerConfig.INTEGRATION_OPEN_PARTIES_AND_CLAIMS.get();
		try {
			OpacCompat.Club club = OpacCompat.clubOf(server, owner.getId());
			helper.assertTrue(club != null && club.id().equals(party.getId()) && club.owner().equals(owner.getId()), "the party is not a club: " + club);

			helper.assertFalse(OpacCompat.inClubClaim(helper.getLevel(), inside, club), "an unclaimed chunk counted as the club's");
			api.getServerClaimsManager().claim(dimension, owner.getId(), 0, chunk.x, chunk.z, false);
			helper.assertTrue(OpacCompat.inClubClaim(helper.getLevel(), inside, club), "the owner's claim is not the club's");

			int before = Clubs.log(server, club.id()).log().size();
			Clubs.alsoLog(server, owner.getId(), "W1CLB", new Logbook.Entry(System.currentTimeMillis(), "", "K2DX", 14.2D, "SSB", "59", "57", ""));
			var log = Clubs.log(server, club.id()).log();
			helper.assertTrue(log.size() == before + 1 && log.entries().getLast().notes().startsWith("op W1CLB"), "the contact is not in the club log, noted with its operator");

			Clubs.of(server).setCallsign(club.id(), "W1CLB");
			helper.assertTrue(Clubs.of(server).callsign(club.id()).equals("W1CLB"), "the club callsign was not kept");

			RadiocraftServerConfig.INTEGRATION_OPEN_PARTIES_AND_CLAIMS.set(false);
			helper.assertTrue(OpacCompat.clubOf(server, owner.getId()) == null, "switched off, the party is still a club");
		}
		finally {
			RadiocraftServerConfig.INTEGRATION_OPEN_PARTIES_AND_CLAIMS.set(saved);
			api.getServerClaimsManager().unclaim(dimension, chunk.x, chunk.z);
			api.getPartyManager().removeParty(party);
		}
	}
}
