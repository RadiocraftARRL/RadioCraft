package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.compat.cctweaked.CcCompat;
import com.arrl.radiocraft.compat.lootr.LootrCompat;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Lootr and CC: Tweaked (2026-11-29). Each test only checks anything in a run with that mod
 * ({@code -PwithLootr}, {@code -PwithCcTweaked}); without it the test passes at once. The mods' classes are only
 * touched in {@link CcTestSupport}, which is not loaded without CC: Tweaked.
 */
@GameTestHolder(Radiocraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class IntegrationGameTests {

	/** Switched off, RadioCraft is on Lootr's loot mod blacklist; back on, it is off it again. */
	@GameTest(template = GameTestUtil.EMPTY)
	public static void lootrSwitchKeepsLootrOutOfOurChests(GameTestHelper helper) {
		if(!LootrCompat.isLoaded()) {
			helper.succeed();
			return;
		}
		boolean saved = com.arrl.radiocraft.RadiocraftServerConfig.INTEGRATION_LOOTR.get();
		try {
			com.arrl.radiocraft.RadiocraftServerConfig.INTEGRATION_LOOTR.set(true);
			LootrCompat.apply();
			helper.assertFalse(LootrCompat.isBlacklisted(), "switched on, RadioCraft is on Lootr's blacklist");
			com.arrl.radiocraft.RadiocraftServerConfig.INTEGRATION_LOOTR.set(false);
			LootrCompat.apply();
			helper.assertTrue(LootrCompat.isBlacklisted(), "switched off, RadioCraft is not on Lootr's blacklist");
		}
		finally {
			com.arrl.radiocraft.RadiocraftServerConfig.INTEGRATION_LOOTR.set(saved);
			LootrCompat.apply();
		}
		helper.succeed();
	}

	/** A radio is a peripheral that tunes and switches; switched off in the config, it is none. */
	@GameTest(template = GameTestUtil.EMPTY)
	public static void ccRadioPeripheralTunes(GameTestHelper helper) {
		if(!CcCompat.isLoaded()) {
			helper.succeed();
			return;
		}
		CcTestSupport.radioTunes(helper);
	}

	/** A message sent from one TNC's peripheral reaches a computer on another TNC as an aprs_packet event. */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 200)
	public static void ccTncSendsAndHearsMessages(GameTestHelper helper) {
		if(!CcCompat.isLoaded()) {
			helper.succeed();
			return;
		}
		CcTestSupport.tncMessages(helper);
	}
}
