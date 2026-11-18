package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.init.RadiocraftBlocks;
import com.arrl.radiocraft.common.perf.RcPerf;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * {@code /rcdebug perf} ({@link RcPerf}, 1.14 step 1): a recording times RadioCraft's block entity tickers (the
 * {@code MixinBoundTickingBlockEntity} applied) and its tick handlers, and stops by itself.
 */
@GameTestHolder(Radiocraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class PerfGameTests {

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 80)
	public static void recordingTimesBlockEntitiesAndHandlers(GameTestHelper helper) {
		helper.setBlock(new BlockPos(1, 1, 1), RadiocraftBlocks.SOLAR_PANEL.get());
		helper.runAfterDelay(2, () -> RcPerf.start(helper.getLevel().getServer(), 1));
		helper.runAfterDelay(30, () -> {
			helper.assertFalse(RcPerf.isRecording(), "The recording should stop after its second");
			String report = RcPerf.currentReport(helper.getLevel().getServer());
			helper.assertTrue(report.contains("be:solar_panel"), "No solar panel row (block entity ticker not timed):\n" + report);
			helper.assertTrue(report.contains("networks"), "No networks row (tick handler not timed):\n" + report);
			helper.succeed();
		});
	}
}
