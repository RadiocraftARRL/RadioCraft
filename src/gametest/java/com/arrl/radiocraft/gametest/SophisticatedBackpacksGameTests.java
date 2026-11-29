package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.compat.sophisticatedbackpacks.SophisticatedBackpacksCompat;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Manpack Radio Upgrade for Sophisticated Backpacks (2026-11-29). Only checks anything in a run with the mod
 * ({@code -PwithSophisticatedBackpacks}); without it each test passes at once. Its classes are only touched in
 * {@link SbTestSupport}.
 */
@GameTestHolder(Radiocraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class SophisticatedBackpacksGameTests {

	@GameTest(template = GameTestUtil.EMPTY)
	public static void sophisticatedBackpackWithTheUpgradeIsTheManpack(GameTestHelper helper) {
		if(SophisticatedBackpacksCompat.isLoaded())
			SbTestSupport.wornIsTheManpack(helper);
		helper.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY)
	public static void sophisticatedUpgradeCraftsBothWays(GameTestHelper helper) {
		if(SophisticatedBackpacksCompat.isLoaded())
			SbTestSupport.craftsBothWays(helper);
		helper.succeed();
	}
}
