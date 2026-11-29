package com.arrl.radiocraft.gametest;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.common.blockentities.WireBundleBlockEntity;
import com.arrl.radiocraft.common.blockentities.WireColourBlockEntity;
import com.arrl.radiocraft.common.blocks.DyedWireBlock;
import com.arrl.radiocraft.common.blocks.LegacyWireChunks;
import com.arrl.radiocraft.common.blocks.Strand;
import com.arrl.radiocraft.common.blocks.VirtualWireState;
import com.arrl.radiocraft.common.blocks.WireBlock;
import com.arrl.radiocraft.common.blocks.WireColours;
import com.arrl.radiocraft.common.init.RadiocraftBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Dyed wire colours as data (1.14, doc/Plan-1.14.md step 2): the dyed blocks have no states of their own, a lone dyed
 * wire is the plain wire and a colour block entity, and saves from before 1.14 (which name each colour with every wire
 * property) keep how each wire was laid and its colour.
 */
@GameTestHolder(Radiocraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class DyedWireDataGameTests {

	private static final BlockPos LONE = new BlockPos(2, 2, 2), BUNDLE = new BlockPos(4, 2, 2);

	private static DyedWireBlock red() {
		return (DyedWireBlock)RadiocraftBlocks.COLOURED_COAX.get(DyeColor.RED).get();
	}

	private static DyedWireBlock blue() {
		return (DyedWireBlock)RadiocraftBlocks.COLOURED_COAX.get(DyeColor.BLUE).get();
	}

	/** A state as a 1.13 save names it: the dyed block's id with the wire's properties. */
	private static CompoundTag saved13(Block dyed, BlockState values) {
		CompoundTag tag = NbtUtils.writeBlockState(values);
		tag.putString("Name", BuiltInRegistries.BLOCK.getKey(dyed).toString());
		return tag;
	}

	private static BlockState laid() {
		return RadiocraftBlocks.COAX_WIRE.get().defaultBlockState().setValue(WireBlock.NORTH, true).setValue(WireBlock.SOUTH, true)
				.setValue(WireBlock.HUG, WireBlock.Edge.EAST);
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 40)
	public static void dyedBlocksHaveOneState(GameTestHelper helper) {
		for(DyeColor colour : DyeColor.values())
			for(var map : List.of(RadiocraftBlocks.COLOURED_COAX, RadiocraftBlocks.COLOURED_WIRE, RadiocraftBlocks.COLOURED_DATA_WIRE))
				helper.assertTrue(map.get(colour).get().getStateDefinition().getPossibleStates().size() == 1, map.get(colour).getId() + " has more than one state");
		VirtualWireState strand = (VirtualWireState)WireColours.strandState(red(), laid());
		helper.assertTrue(strand.getBlock() == red() && strand.getValue(WireBlock.NORTH) && strand.getValue(WireBlock.HUG) == WireBlock.Edge.EAST, "strand " + strand);
		helper.assertTrue(strand.setValue(WireBlock.EAST, true) == WireColours.strandState(red(), laid().setValue(WireBlock.EAST, true)), "virtual states are not interned");
		helper.succeed();
	}

	/** A structure saved by 1.13: a lone red coax and a bundle of red and blue, all laid north-south along an east wall. */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 40)
	public static void structureFrom113KeepsColoursAndLay(GameTestHelper helper) {
		CompoundTag template = new CompoundTag();
		ListTag size = new ListTag();
		for(int n : new int[] {1, 1, 3})
			size.add(IntTag.valueOf(n));
		template.put("size", size);
		ListTag palette = new ListTag();
		palette.add(saved13(red(), laid()));
		palette.add(NbtUtils.writeBlockState(RadiocraftBlocks.WIRE_BUNDLE.get().defaultBlockState()));
		template.put("palette", palette);
		ListTag strands = new ListTag();
		strands.add(saved13(red(), laid()));
		strands.add(saved13(blue(), laid()));
		CompoundTag bundleNbt = new CompoundTag();
		bundleNbt.put("strands", strands);
		bundleNbt.putString("id", Radiocraft.MOD_ID + ":wire_bundle");
		ListTag blocks = new ListTag();
		blocks.add(block(0, 0, 0, 0, null));
		blocks.add(block(0, 0, 2, 1, bundleNbt));
		template.put("blocks", blocks);
		template.putInt("DataVersion", net.minecraft.SharedConstants.getCurrentVersion().getDataVersion().getVersion());

		StructureTemplate structure = new StructureTemplate();
		structure.load(helper.getLevel().holderLookup(Registries.BLOCK), template);
		BlockPos at = helper.absolutePos(LONE);
		structure.placeInWorld(helper.getLevel(), at, at, new StructurePlaceSettings().setKnownShape(true), RandomSource.create(1L), Block.UPDATE_CLIENTS);
		{ // As placed: later the bundle's strands are laid again from what is round them (nothing here).
			BlockState world = helper.getLevel().getBlockState(at);
			helper.assertTrue(world == laid(), "the lone wire is " + world + ", not plain coax laid as saved");
			helper.assertTrue(Strand.at(helper.getLevel(), at).equals(List.of(new Strand(at, red()))), "the lone wire is not red: " + Strand.at(helper.getLevel(), at));
			WireBundleBlockEntity bundle = GameTestUtil.blockEntity(helper, LONE.south(2), WireBundleBlockEntity.class);
			BlockState redStrand = bundle.strand(red()), blueStrand = bundle.strand(blue());
			helper.assertTrue(redStrand != null && blueStrand != null, "bundle strands " + bundle.strands());
			helper.assertTrue(WireColours.worldState(redStrand) == laid() && WireColours.worldState(blueStrand) == laid(), "the bundle's strands lost how they were laid: " + bundle.strands());
			helper.succeed();
		}
	}

	private static CompoundTag block(int x, int y, int z, int state, CompoundTag nbt) {
		CompoundTag tag = new CompoundTag();
		ListTag pos = new ListTag();
		pos.add(IntTag.valueOf(x));
		pos.add(IntTag.valueOf(y));
		pos.add(IntTag.valueOf(z));
		tag.put("pos", pos);
		tag.putInt("state", state);
		if(nbt != null)
			tag.put("nbt", nbt);
		return tag;
	}

	/**
	 * A chunk with a lone red coax, saved, then made to look as 1.13 saved it (the colour as the block, no colour block
	 * entity): the conversion as it loads gives back the plain coax laid the same, and its colour at that position only.
	 */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 40)
	public static void chunkFrom113KeepsColoursAndLay(GameTestHelper helper) {
		BlockPos at = helper.absolutePos(LONE);
		helper.setBlock(LONE.east(), Blocks.STONE); // Something else in the same section, so the palette has several entries.
		WireColours.place(helper.getLevel(), at, WireColours.strandState(red(), laid()), Block.UPDATE_CLIENTS); // No updates: laid as given.
		helper.runAfterDelay(1, () -> {
			helper.assertTrue(helper.getLevel().getBlockEntity(at) instanceof WireColourBlockEntity entity && entity.colour() == DyeColor.RED, "no red colour block entity");
			CompoundTag chunk = ChunkSerializer.write(helper.getLevel(), helper.getLevel().getChunk(at));
			String plainName = BuiltInRegistries.BLOCK.getKey(RadiocraftBlocks.COAX_WIRE.get()).toString(), redName = BuiltInRegistries.BLOCK.getKey(red()).toString();
			int renamed = 0;
			for(Tag section : chunk.getList("sections", Tag.TAG_COMPOUND))
				for(Tag entry : ((CompoundTag)section).getCompound("block_states").getList("palette", Tag.TAG_COMPOUND))
					if(((CompoundTag)entry).getString("Name").equals(plainName) && NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), (CompoundTag)entry) == laid()) {
						((CompoundTag)entry).putString("Name", redName);
						renamed++;
					}
			helper.assertTrue(renamed == 1, "the laid coax is " + renamed + " palette entries");
			ListTag entities = chunk.getList("block_entities", Tag.TAG_COMPOUND);
			entities.removeIf(entity -> ((CompoundTag)entity).getString("id").endsWith(":wire_colour"));
			chunk.put("block_entities", entities);

			LegacyWireChunks.rewrite(chunk);

			int colours = 0;
			for(Tag entity : chunk.getList("block_entities", Tag.TAG_COMPOUND)) {
				CompoundTag tag = (CompoundTag)entity;
				if(!tag.getString("id").endsWith(":wire_colour"))
					continue;
				colours++;
				helper.assertTrue(new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z")).equals(at) && tag.getString("colour").equals("red"),
						"a colour block entity at " + tag);
			}
			helper.assertTrue(colours == 1, colours + " colour block entities, not 1");
			for(Tag section : chunk.getList("sections", Tag.TAG_COMPOUND))
				for(Tag entry : ((CompoundTag)section).getCompound("block_states").getList("palette", Tag.TAG_COMPOUND))
					helper.assertFalse(((CompoundTag)entry).getString("Name").equals(redName), "a dyed block is left in the palette");
			ChunkPos chunkPos = new ChunkPos(at);
			helper.assertTrue(chunk.getInt("xPos") == chunkPos.x && chunk.getInt("zPos") == chunkPos.z, "chunk position");
			helper.succeed();
		});
	}

	/** Breaking a lone dyed wire drops its colour; picking it gives its colour. */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 40)
	public static void loneDyedWireDropsItsColour(GameTestHelper helper) {
		helper.setBlock(LONE.below(), Blocks.STONE);
		GameTestUtil.placeWire(helper, LONE, red());
		helper.runAfterDelay(1, () -> {
			BlockPos at = helper.absolutePos(LONE);
			List<net.minecraft.world.item.ItemStack> drops = Block.getDrops(helper.getLevel().getBlockState(at), helper.getLevel(), at, helper.getLevel().getBlockEntity(at));
			helper.assertTrue(drops.size() == 1 && drops.getFirst().is(red().asItem()), "drops " + drops);
			helper.succeed();
		});
	}

	/**
	 * A lone dyed wire keeps its colour on the client after a reload (2026-11-28, the maintainer's roof and the coax down
	 * the outside wall drawn plain): the client makes a chunk's block entities from its blocks, then fills them from the
	 * server's data, so on the client's thread a wire that may be dyed makes an empty one for the colour to go into. The
	 * server still makes none for plain wire.
	 */
	@GameTest(template = GameTestUtil.EMPTY)
	public static void loneDyedWireKeepsItsColourOnTheClient(GameTestHelper helper) {
		WireBlock coax = (WireBlock)RadiocraftBlocks.COAX_WIRE.get();
		BlockPos pos = helper.absolutePos(LONE);
		BlockState state = coax.defaultBlockState();
		helper.assertTrue(coax.newBlockEntity(pos, state) == null, "Plain wire on the server has a colour block entity");
		net.minecraft.world.level.block.entity.BlockEntity[] made = new net.minecraft.world.level.block.entity.BlockEntity[1];
		Thread client = new Thread(() -> {
			WireColours.markClientThread();
			made[0] = coax.newBlockEntity(pos, state);
		});
		client.start();
		try {
			client.join();
		}
		catch(InterruptedException e) {
			Thread.currentThread().interrupt();
		}
		helper.assertTrue(made[0] instanceof WireColourBlockEntity, "The client made no block entity for the wire's colour");
		CompoundTag data = new WireColourBlockEntity(pos, state, DyeColor.RED).getUpdateTag(helper.getLevel().registryAccess());
		made[0].loadWithComponents(data, helper.getLevel().registryAccess());
		helper.assertTrue(((WireColourBlockEntity)made[0]).colour() == DyeColor.RED, "The server's colour did not reach the client's block entity");
		helper.succeed();
	}
}
