package com.arrl.radiocraft.common.blockentities;

import com.arrl.radiocraft.common.init.RadiocraftBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A lone dyed wire's colour (1.14, doc/Plan-1.14.md step 2), on the plain wire's block: the dyed colours have no block
 * states of their own ({@link com.arrl.radiocraft.common.blocks.DyedWireBlock}). Plain wire has none of these.
 */
public class WireColourBlockEntity extends BlockEntity {

	@Nullable
	private DyeColor colour;

	public WireColourBlockEntity(BlockPos pos, BlockState state) {
		this(pos, state, null);
	}

	public WireColourBlockEntity(BlockPos pos, BlockState state, @Nullable DyeColor colour) {
		super(RadiocraftBlockEntities.WIRE_COLOUR.get(), pos, state);
		this.colour = colour;
	}

	@Nullable
	public DyeColor colour() {
		return colour;
	}

	/** Sets the colour; the caller deals with the networks and neighbours ({@code WireColours}). */
	public void setColour(@Nullable DyeColor colour) {
		if(this.colour == colour)
			return;
		this.colour = colour;
		setChanged();
		if(level != null && !level.isClientSide)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	@Override
	protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
		super.saveAdditional(tag, registries);
		if(colour != null)
			tag.putString("colour", colour.getSerializedName());
	}

	@Override
	protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
		super.loadAdditional(tag, registries);
		colour = tag.contains("colour") ? DyeColor.byName(tag.getString("colour"), null) : null;
	}

	@Override
	public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
		return saveWithoutMetadata(registries);
	}

	@Nullable
	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public void onDataPacket(@NotNull Connection net, @NotNull ClientboundBlockEntityDataPacket pkt, HolderLookup.@NotNull Provider registries) {
		super.onDataPacket(net, pkt, registries);
		redraw();
	}

	@Override
	public void handleUpdateTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
		super.handleUpdateTag(tag, registries);
		redraw();
	}

	/** The wire's look and its neighbours' depend on its colour: have them drawn again. */
	private void redraw() {
		if(level != null && level.isClientSide) {
			requestModelDataUpdate();
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
			for(net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
				BlockPos next = worldPosition.relative(dir);
				level.sendBlockUpdated(next, level.getBlockState(next), level.getBlockState(next), Block.UPDATE_CLIENTS);
			}
		}
	}
}
