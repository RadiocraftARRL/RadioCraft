package com.arrl.radiocraft.compat.opac;

import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.compat.Integrations;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Open Parties and Claims (2026-11-29): a party is a ham club (common/club). Its owner gives it a club callsign; a
 * radio interface or Headless TNC in a claim of the party's can be made a club station, sending as the club call
 * whichever member works it; and every verified contact a member makes also goes into the club's shared log. Claims
 * themselves need nothing from RadioCraft: Open Parties and Claims already guards the blocks radios, poles and pull
 * stations are worked through. Safe to call without it; {@link OpacIntegration} touches its API.
 */
public final class OpacCompat {

	public static final String MOD_ID = "openpartiesandclaims";

	/** A party as RadioCraft sees it: its id (the club log's key), its name and its owner. */
	public record Club(UUID id, String name, UUID owner) {}

	private OpacCompat() {
	}

	public static boolean isLoaded() {
		return ModList.get().isLoaded(MOD_ID);
	}

	/** Installed and switched on in the server config. */
	public static boolean active() {
		return isLoaded() && Integrations.on(RadiocraftServerConfig.INTEGRATION_OPEN_PARTIES_AND_CLAIMS);
	}

	/** The party {@code player} is in, or null (none, or the integration off). */
	@Nullable
	public static Club clubOf(MinecraftServer server, UUID player) {
		return active() ? OpacIntegration.clubOf(server, player) : null;
	}

	/** True if {@code pos} is in a chunk claimed by a member of {@code club}. */
	public static boolean inClubClaim(ServerLevel level, BlockPos pos, Club club) {
		if(!active())
			return false;
		UUID claimer = OpacIntegration.claimOwner(level, pos);
		if(claimer == null)
			return false;
		Club theirs = OpacIntegration.clubOf(level.getServer(), claimer);
		return theirs != null && theirs.id().equals(club.id());
	}
}
