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

	/** A repeater the server knows of becomes a marker on BlueMap's map of its level. */
	@GameTest(template = GameTestUtil.EMPTY)
	public static void blueMapMarksRepeaters(GameTestHelper helper) {
		if(!com.arrl.radiocraft.compat.bluemap.BlueMapCompat.isLoaded()) {
			helper.succeed();
			return;
		}
		java.util.UUID id = java.util.UUID.randomUUID();
		int before = com.arrl.radiocraft.compat.bluemap.BlueMapCompat.repeaterMarkers(helper.getLevel());
		com.arrl.radiocraft.common.radio.RepeaterRegistry.update(id, helper.getLevel().dimension(), helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1)),
				"W1MAP", 146_940_000.0F, 146_340_000.0F, 100.0F, 0.0F, false);
		try {
			helper.assertTrue(com.arrl.radiocraft.compat.bluemap.BlueMapCompat.repeaterMarkers(helper.getLevel()) == before + 1, "the repeater is not marked");
			String escaped = com.arrl.radiocraft.compat.bluemap.BlueMapCompat.html("<script>alert('x')</script>&");
			helper.assertTrue(!escaped.contains("<") && !escaped.contains("'") && escaped.endsWith("&amp;"), "a callsign is not escaped for the map: " + escaped);
		}
		finally {
			com.arrl.radiocraft.common.radio.RepeaterRegistry.remove(id);
		}
		helper.succeed();
	}

	/** A party is a club: its owner's claims are the club's, members' contacts go in the club log, and the switch turns it off. */
	@GameTest(template = GameTestUtil.EMPTY)
	public static void opacPartyIsAClub(GameTestHelper helper) {
		if(com.arrl.radiocraft.compat.opac.OpacCompat.isLoaded())
			OpacTestSupport.clubs(helper);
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
