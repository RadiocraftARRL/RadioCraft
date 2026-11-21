package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.entities.AntennaWire;
import com.arrl.radiocraft.common.init.RadiocraftBlocks;
import com.arrl.radiocraft.common.init.RadiocraftItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Stringing an antenna wire uses one antenna wire item per 16 blocks of it (2026-11-21), and taking it down gives them
 * back; before, stringing used nothing, so one item strung any number of wires of any length.
 */
@GameTestHolder(Radiocraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class AntennaWireItemGameTests {

    private static final BlockPos A = new BlockPos(1, 2, 1), B = new BlockPos(14, 2, 14); // About 18.4 blocks: 2 items.

    private static InteractionResult click(GameTestHelper helper, Player player, BlockPos at) {
        BlockPos abs = helper.absolutePos(at);
        return player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)));
    }

    @GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 100)
    public static void aWireCostsByLengthAndComesBack(GameTestHelper helper) {
        helper.setBlock(A, RadiocraftBlocks.ANTENNA_CONNECTOR.get());
        helper.setBlock(B, RadiocraftBlocks.ANTENNA_CONNECTOR.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RadiocraftItems.ANTENNA_WIRE.get(), 1));

        click(helper, player, A);
        helper.assertTrue(click(helper, player, B) == InteractionResult.FAIL, "An 18 block wire was strung with 1 antenna wire");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "A wire that could not be strung used some up");

        player.getMainHandItem().setCount(3);
        click(helper, player, B);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "Stringing 18 blocks left " + player.getMainHandItem().getCount() + " of 3");
        List<AntennaWire> wires = helper.getLevel().getEntitiesOfClass(AntennaWire.class, new AABB(helper.absolutePos(A)).inflate(1.0D));
        helper.assertTrue(wires.size() == 1 && wires.get(0).getWireHolder() == null, "No strung wire at the start");

        wires.get(0).kill();
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(A)).inflate(2.0D));
        int back = drops.stream().filter(item -> item.getItem().is(RadiocraftItems.ANTENNA_WIRE.get())).mapToInt(item -> item.getItem().getCount()).sum();
        helper.assertTrue(back == 2, "Taking the wire down gave back " + back + " antenna wire");
        helper.succeed();
    }

    @GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 100)
    public static void aFarEndInAnUnloadedChunkIsNotLoaded(GameTestHelper helper) {
        helper.setBlock(A, RadiocraftBlocks.ANTENNA_CONNECTOR.get());
        AntennaWire wire = new AntennaWire(helper.getLevel(), helper.absolutePos(A));
        helper.getLevel().addFreshEntity(wire);
        BlockPos far = helper.absolutePos(A).offset(30_000, 0, 30_000);
        wire.setEndPos(far);
        helper.assertFalse(helper.getLevel().isLoaded(far), "The far end's chunk is loaded already");
        helper.assertTrue(wire.survives(), "A wire whose far end is not loaded fell");
        helper.assertFalse(helper.getLevel().isLoaded(far), "Checking the wire loaded its far end's chunk");
        wire.discard();
        helper.succeed();
    }
}
