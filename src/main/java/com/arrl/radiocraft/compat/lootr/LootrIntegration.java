package com.arrl.radiocraft.compat.lootr;

import com.arrl.radiocraft.Radiocraft;
import noobanidus.mods.lootr.common.api.LootrAPI;

import java.util.Set;

/** The part of {@link LootrCompat} that uses Lootr's API: only loaded with Lootr installed. */
final class LootrIntegration {

	/** True while RadioCraft put itself on the blacklist (so turning the switch back on never takes off an admin's own entry). */
	private static boolean added = false;

	private LootrIntegration() {
	}

	static void blacklistRadiocraft(boolean blacklist) {
		try {
			Set<String> mods = LootrAPI.getLootModidBlacklist();
			if(blacklist && !mods.contains(Radiocraft.MOD_ID)) {
				mods.add(Radiocraft.MOD_ID);
				added = true;
			}
			else if(!blacklist && added) {
				mods.remove(Radiocraft.MOD_ID);
				added = false;
			}
		}
		catch(UnsupportedOperationException | NullPointerException e) {
			Radiocraft.LOGGER.warn("Could not change Lootr's loot mod blacklist ({}); to keep Lootr out of RadioCraft's chests, add {} to"
					+ " loot_modid_blacklist in Lootr's own config", e.toString(), Radiocraft.MOD_ID);
		}
	}

	/** True if RadioCraft is on Lootr's loot mod blacklist (for tests). */
	static boolean isBlacklisted() {
		return LootrAPI.getLootModidBlacklist().contains(Radiocraft.MOD_ID);
	}
}
