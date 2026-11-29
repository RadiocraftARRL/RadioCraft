package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.compat.travelersbackpack.TravelersBackpackCompat;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Manpack Radio Upgrade for Traveler's Backpack (2026-11-29). Only checks anything in a run with the mod
 * ({@code ./gradlew runGameTestServer -PwithTravelersBackpack}); without it each test passes at once, and RadioCraft must
 * still load and run, which every other test shows. The mod's own classes are only touched in
 * {@link TravelersBackpackTestSupport}, which is not loaded without it.
 */
@GameTestHolder(Radiocraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class TravelersBackpackGameTests {

	/** A worn backpack with the upgrade is the player's manpack; a setting changed on it stays in the backpack. */
	@GameTest(template = GameTestUtil.EMPTY)
	public static void wornBackpackWithTheUpgradeIsTheManpack(GameTestHelper helper) {
		if(!TravelersBackpackCompat.isLoaded()) {
			helper.succeed();
			return;
		}
		TravelersBackpackTestSupport.wornBackpackIsTheManpack(helper);
		helper.succeed();
	}

	/** Manpack + Blank Upgrade makes the upgrade with its settings, and the upgrade alone gives the manpack back. */
	@GameTest(template = GameTestUtil.EMPTY)
	public static void upgradeCraftsBothWaysKeepingTheManpack(GameTestHelper helper) {
		if(!TravelersBackpackCompat.isLoaded()) {
			helper.succeed();
			return;
		}
		TravelersBackpackTestSupport.craftsBothWays(helper);
		helper.succeed();
	}

	/** With its switch off in the server config, the upgrade is no manpack and does not craft. */
	@GameTest(template = GameTestUtil.EMPTY)
	public static void switchedOffTheUpgradeDoesNothing(GameTestHelper helper) {
		if(!TravelersBackpackCompat.isLoaded()) {
			helper.succeed();
			return;
		}
		TravelersBackpackTestSupport.switchedOff(helper);
		helper.succeed();
	}
}
