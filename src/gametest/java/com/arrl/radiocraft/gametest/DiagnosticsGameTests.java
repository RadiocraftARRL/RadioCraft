package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.diagnostics.Diagnostics;
import com.arrl.radiocraft.common.diagnostics.RadiocraftErrorLog;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/** RadioCraft Diagnostics (2026-11-29): its checks on a working server, the log watcher, and the benchmark. */
@GameTestHolder(Radiocraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class DiagnosticsGameTests {

	private static FakePlayer player(GameTestHelper helper, String name) {
		FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(("diag-" + name).getBytes()), name));
		var at = helper.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2));
		player.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
		return player;
	}

	/** The parts that must work on any server (bands, recipes, the signal through blocks) pass; every check has words. */
	@GameTest(template = GameTestUtil.EMPTY)
	public static void checksPassOnAWorkingServer(GameTestHelper helper) {
		ListTag checks = Diagnostics.checks(player(helper, "checks"));
		helper.assertTrue(checks.size() >= 6, "only " + checks.size() + " checks");
		for(Tag tag : checks) {
			CompoundTag check = (CompoundTag)tag;
			helper.assertFalse(check.getString("n").isEmpty() || check.getString("d").isEmpty(), "a check with no name or words: " + check);
			String name = check.getString("n");
			if(name.equals("Bands") || name.equals("Recipes") || name.equals("Signal through blocks"))
				helper.assertTrue(check.getString("s").equals(Diagnostics.OK), name + " is not OK: " + check.getString("d"));
		}
		helper.assertTrue(Diagnostics.modList().contains(Radiocraft.MOD_ID), "the mod list leaves RadioCraft out");
		helper.succeed();
	}

	/** An error a RadioCraft logger writes is counted and kept for the report. */
	@GameTest(template = GameTestUtil.EMPTY)
	public static void logWatcherCountsOurErrors(GameTestHelper helper) {
		int before = RadiocraftErrorLog.errors();
		LoggerFactory.getLogger("com.arrl.radiocraft.gametest.Diagnostics").error("Diagnostics GameTest: a pretend error");
		LoggerFactory.getLogger("some.other.mod").error("not ours");
		helper.assertTrue(RadiocraftErrorLog.errors() == before + 1, "counted " + (RadiocraftErrorLog.errors() - before) + " errors, not 1");
		helper.assertTrue(RadiocraftErrorLog.lines().getLast().contains("a pretend error"), "not kept: " + RadiocraftErrorLog.lines());
		helper.succeed();
	}

	/** A benchmark runs for its ticks and then finishes. */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = Diagnostics.BENCHMARK_TICKS + 60)
	public static void benchmarkFinishes(GameTestHelper helper) {
		FakePlayer player = player(helper, "bench");
		Diagnostics.startBenchmark(player);
		helper.assertTrue(Diagnostics.benchmarking(player.getUUID()), "the benchmark did not start");
		helper.succeedWhen(() -> helper.assertFalse(Diagnostics.benchmarking(player.getUUID()), "still running"));
	}
}
