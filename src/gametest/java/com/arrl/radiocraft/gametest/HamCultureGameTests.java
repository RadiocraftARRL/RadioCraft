package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.advancements.RadiocraftAdvancements;
import com.arrl.radiocraft.common.blockentities.VHFRepeaterBlockEntity;
import com.arrl.radiocraft.common.blocks.IambicKeyerBlock;
import com.arrl.radiocraft.common.init.RadiocraftBlocks;
import com.arrl.radiocraft.common.init.RadiocraftItems;
import com.arrl.radiocraft.common.radio.Band;
import com.arrl.radiocraft.common.radio.BandEdges;
import com.arrl.radiocraft.common.radio.distant.DistantStations;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.time.LocalDate;

/** Ham radio culture's easter eggs (2026-11-20): kerchunkers, Straight Key Night, Old Betsy, the Buzzer and W1AW. */
@GameTestHolder(Radiocraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class HamCultureGameTests {

	private static final String BATCH = "ham_culture";

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 40, batch = BATCH)
	public static void theThirdKerchunkGetsAQuestionMark(GameTestHelper helper) {
		BlockPos at = new BlockPos(2, 2, 2);
		helper.setBlock(at, RadiocraftBlocks.VHF_REPEATER.get());
		VHFRepeaterBlockEntity repeater = GameTestUtil.blockEntity(helper, at, VHFRepeaterBlockEntity.class);
		helper.assertFalse(repeater.kerchunked(4, 100), "first kerchunk");
		helper.assertFalse(repeater.kerchunked(6, 200), "second kerchunk");
		helper.assertTrue(repeater.kerchunked(3, 300), "the third kerchunk in a row should get its ?");
		helper.assertFalse(repeater.kerchunked(3, 400), "it starts counting again after the ?");
		helper.assertFalse(repeater.kerchunked(200, 500), "a real over");
		helper.assertFalse(repeater.kerchunked(3, 600), "a real over in between resets the count");
		helper.assertFalse(repeater.kerchunked(3, 700), "");
		helper.assertTrue(repeater.kerchunked(3, 800), "three in a row again");
		helper.assertFalse(repeater.kerchunked(3, 900), "");
		helper.assertFalse(repeater.kerchunked(3, 900 + VHFRepeaterBlockEntity.KERCHUNK_GAP_TICKS + 1), "too far apart");
		helper.assertFalse(repeater.kerchunked(3, 1000 + VHFRepeaterBlockEntity.KERCHUNK_GAP_TICKS + 1), "");
		helper.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 20, batch = BATCH)
	public static void straightKeyNightIsNewYearsDay(GameTestHelper helper) {
		helper.assertTrue(RadiocraftAdvancements.straightKeyNight(LocalDate.of(2027, 1, 1)), "1 January");
		helper.assertFalse(RadiocraftAdvancements.straightKeyNight(LocalDate.of(2026, 12, 31)), "31 December");
		helper.assertFalse(RadiocraftAdvancements.straightKeyNight(LocalDate.of(2027, 1, 2)), "2 January");
		helper.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 20, batch = BATCH)
	public static void oldBetsyKnowsHerName(GameTestHelper helper) {
		ItemStack keyer = new ItemStack(RadiocraftItems.IAMBIC_KEYER.get());
		helper.assertFalse(IambicKeyerBlock.named(keyer, IambicKeyerBlock.OLD_BETSY), "an unnamed keyer");
		keyer.set(DataComponents.CUSTOM_NAME, Component.literal(" old betsy "));
		helper.assertTrue(IambicKeyerBlock.named(keyer, IambicKeyerBlock.OLD_BETSY), "renamed in an anvil");
		helper.setBlock(new BlockPos(3, 2, 3), RadiocraftBlocks.IAMBIC_KEYER.get().defaultBlockState().setValue(IambicKeyerBlock.SPARK, true));
		helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 3)).getValue(IambicKeyerBlock.SPARK), "the spark gap state");
		helper.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 60, batch = BATCH)
	public static void theBuzzerAndW1awAreOnTheAir(GameTestHelper helper) {
		Band eighty = Band.getBand(DistantStations.BUZZER_HZ);
		helper.assertTrue(eighty != null && eighty.name().equals("80m"), "4625 kHz is not on 80m's dial: " + eighty);
		helper.assertTrue(BandEdges.tuneMax(eighty) >= DistantStations.BUZZER_HZ, "80m does not tune to the Buzzer");
		for(float hz : DistantStations.W1AW_HZ)
			helper.assertTrue(Band.getBand(hz) != null, "no band for W1AW on " + hz);
		helper.succeedWhen(() -> {
			helper.assertTrue(DistantStations.buzzer() != null, "the Buzzer is not on the air");
			helper.assertTrue(DistantStations.w1aw() != null, "W1AW is not on the air");
		});
	}
}
