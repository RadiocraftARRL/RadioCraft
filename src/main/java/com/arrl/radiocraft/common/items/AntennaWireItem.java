package com.arrl.radiocraft.common.items;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.api.capabilities.IAntennaWireHolderCapability;
import com.arrl.radiocraft.common.capabilities.RadiocraftCapabilities;
import com.arrl.radiocraft.common.entities.AntennaWire;
import com.arrl.radiocraft.common.init.RadiocraftTags.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.arrl.radiocraft.RadiocraftServerConfig;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.NotNull;

public class AntennaWireItem extends Item {

    public AntennaWireItem(Properties properties) {
        super(properties);
    }

    /**
     * Called when this item is used when targeting a Block
     */
    public @NotNull InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();

        if(state.is(Blocks.ANTENNA_WIRE_HOLDERS)) {
            level.gameEvent(GameEvent.BLOCK_ATTACH, pos, GameEvent.Context.of(player));
            if (!level.isClientSide && player != null) {
                IAntennaWireHolderCapability cap = player.getCapability(RadiocraftCapabilities.ANTENNA_WIRE_HOLDERS);
                if (cap != null) {
                    BlockPos heldPos = cap.getHeldPos(player);
                    if(heldPos == null) {
                        AntennaWire entity = AntennaWire.createWire(level, pos, player);
                        player.displayClientMessage(Component.translatable("message.radiocraft.antenna_wire.started", pos.toShortString()), true);
                        entity.playSound(SoundEvents.LEASH_KNOT_PLACE, 1.0F, 1.0F);
                        level.playSound(null, entity.blockPosition(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                        cap.setHeldPos(player, pos);
                    } else {
                        if(!pos.equals(cap.getHeldPos(player))) { // Do not allow wire to be created with identical start and end points.
                            AntennaWire entity = AntennaWire.getFirstHeldWire(level, heldPos, player);
                            // Its length decides what it costs (2026-11-21: stringing used nothing, so one wire strung
                            // any number, of any length). Too long, or too few in the inventory: it stays in hand.
                            double length = Math.sqrt(heldPos.distSqr(pos));
                            int max = RadiocraftServerConfig.ANTENNA_WIRE_MAX_LENGTH.get();
                            if(entity != null && length > max) {
                                player.displayClientMessage(Component.translatable("message.radiocraft.antenna_wire.too_long", (int)Math.ceil(length), max), true);
                                return InteractionResult.FAIL;
                            }
                            int needed = AntennaWire.itemsFor(length);
                            if(entity != null && !player.getAbilities().instabuild && count(player) < needed) {
                                player.displayClientMessage(Component.translatable("message.radiocraft.antenna_wire.not_enough", needed, (int)Math.ceil(length)), true);
                                return InteractionResult.FAIL;
                            }
                            if(entity != null) {
                                if(!player.getAbilities().instabuild)
                                    use(player, context.getItemInHand(), needed);
                                else
                                    entity.setNoDrops();
                                player.displayClientMessage(Component.translatable("message.radiocraft.antenna_wire.ended", pos.toShortString(), (int)Math.ceil(length), needed), true);
                                entity.setEndPos(pos);
                                entity.setHolder(null);
                                level.playSound(null, entity.getEndPos(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                                entity.strung(); // Its balun, and any balun near it (a Moxon's reflector touches none).
                            } else {
                                Radiocraft.LOGGER.warn("Could not find player's first held wire.");
                            }
                            cap.setHeldPos(player, null);
                        } else {
                            player.displayClientMessage(Component.translatable("message.radiocraft.antenna_wire.same_place"), true);
                        }
                    }
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        } else {
            return InteractionResult.PASS;
        }
    }

    /** How many antenna wires {@code player} carries. */
    private static int count(Player player) {
        int count = 0;
        for(ItemStack stack : player.getInventory().items)
            if(stack.getItem() instanceof AntennaWireItem)
                count += stack.getCount();
        if(player.getOffhandItem().getItem() instanceof AntennaWireItem)
            count += player.getOffhandItem().getCount();
        return count;
    }

    /** Takes {@code count} antenna wires from {@code player}, the stack in hand first. */
    private static void use(Player player, ItemStack inHand, int count) {
        int taken = Math.min(count, inHand.getCount());
        inHand.shrink(taken);
        count -= taken;
        java.util.List<ItemStack> stacks = new java.util.ArrayList<>(player.getInventory().items);
        stacks.add(player.getOffhandItem());
        for(ItemStack stack : stacks) {
            if(count <= 0)
                break;
            if(stack.getItem() instanceof AntennaWireItem) {
                taken = Math.min(count, stack.getCount());
                stack.shrink(taken);
                count -= taken;
            }
        }
    }
}
