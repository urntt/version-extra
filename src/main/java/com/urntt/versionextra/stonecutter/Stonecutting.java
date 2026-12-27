package com.urntt.versionextra.stonecutter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.BlockQuartz;
import net.minecraft.block.BlockRedSandstone;
import net.minecraft.block.BlockSandStone;
import net.minecraft.block.BlockStone;
import net.minecraft.block.BlockStoneBrick;
import net.minecraft.block.BlockStoneSlab;
import net.minecraft.block.BlockStoneSlabNew;
import net.minecraft.block.BlockWall;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

/** What stonecutters cut out of one block: the recipes of the newer game whose blocks 1.8.9 has, in the order it shows them. */
public final class Stonecutting {
	private static final List<Cut> CUTS = new ArrayList<>();
	/** Slabs are the only ones of which a block gives two. */
	private static final int SLABS = 2;

	static {
		ItemStack cobblestoneSlab = slab(BlockStoneSlab.EnumType.COBBLESTONE);
		ItemStack cobblestoneStairs = new ItemStack(Blocks.stone_stairs);
		ItemStack cobblestoneWall = new ItemStack(Blocks.cobblestone_wall, 1, BlockWall.EnumType.NORMAL.getMetadata());
		ItemStack stoneBricks = new ItemStack(Blocks.stonebrick, 1, BlockStoneBrick.EnumType.DEFAULT.getMetadata());
		ItemStack chiseledStoneBricks = new ItemStack(Blocks.stonebrick, 1, BlockStoneBrick.EnumType.CHISELED.getMetadata());
		ItemStack stoneBrickSlab = slab(BlockStoneSlab.EnumType.SMOOTHBRICK);
		ItemStack stoneBrickStairs = new ItemStack(Blocks.stone_brick_stairs);
		add(stone(BlockStone.EnumType.STONE), chiseledStoneBricks, new ItemStack(Blocks.cobblestone), cobblestoneSlab, cobblestoneStairs,
				cobblestoneWall, stoneBrickSlab, stoneBrickStairs, stoneBricks, slab(BlockStoneSlab.EnumType.STONE));
		add(stoneBricks, chiseledStoneBricks, stoneBrickSlab, stoneBrickStairs);
		add(new ItemStack(Blocks.cobblestone), cobblestoneSlab, cobblestoneStairs, cobblestoneWall);
		add(new ItemStack(Blocks.mossy_cobblestone), new ItemStack(Blocks.cobblestone_wall, 1, BlockWall.EnumType.MOSSY.getMetadata()));
		add(stone(BlockStone.EnumType.GRANITE), stone(BlockStone.EnumType.GRANITE_SMOOTH));
		add(stone(BlockStone.EnumType.DIORITE), stone(BlockStone.EnumType.DIORITE_SMOOTH));
		add(stone(BlockStone.EnumType.ANDESITE), stone(BlockStone.EnumType.ANDESITE_SMOOTH));
		add(new ItemStack(Blocks.sandstone, 1, BlockSandStone.EnumType.DEFAULT.getMetadata()),
				new ItemStack(Blocks.sandstone, 1, BlockSandStone.EnumType.CHISELED.getMetadata()),
				new ItemStack(Blocks.sandstone, 1, BlockSandStone.EnumType.SMOOTH.getMetadata()),
				slab(BlockStoneSlab.EnumType.SAND), new ItemStack(Blocks.sandstone_stairs));
		add(new ItemStack(Blocks.red_sandstone, 1, BlockRedSandstone.EnumType.DEFAULT.getMetadata()),
				new ItemStack(Blocks.red_sandstone, 1, BlockRedSandstone.EnumType.CHISELED.getMetadata()),
				new ItemStack(Blocks.red_sandstone, 1, BlockRedSandstone.EnumType.SMOOTH.getMetadata()),
				new ItemStack(Blocks.stone_slab2, SLABS, BlockStoneSlabNew.EnumType.RED_SANDSTONE.getMetadata()),
				new ItemStack(Blocks.red_sandstone_stairs));
		add(new ItemStack(Blocks.quartz_block, 1, BlockQuartz.EnumType.DEFAULT.getMetadata()),
				new ItemStack(Blocks.quartz_block, 1, BlockQuartz.EnumType.CHISELED.getMetadata()),
				new ItemStack(Blocks.quartz_block, 1, BlockQuartz.EnumType.LINES_Y.getMetadata()),
				slab(BlockStoneSlab.EnumType.QUARTZ), new ItemStack(Blocks.quartz_stairs));
		add(new ItemStack(Blocks.brick_block), slab(BlockStoneSlab.EnumType.BRICK), new ItemStack(Blocks.brick_stairs));
		add(new ItemStack(Blocks.nether_brick), slab(BlockStoneSlab.EnumType.NETHERBRICK), new ItemStack(Blocks.nether_brick_stairs));
	}

	private Stonecutting() {
	}

	private static ItemStack stone(final BlockStone.EnumType type) {
		return new ItemStack(Blocks.stone, 1, type.getMetadata());
	}

	private static ItemStack slab(final BlockStoneSlab.EnumType type) {
		return new ItemStack(Blocks.stone_slab, SLABS, type.getMetadata());
	}

	private static void add(final ItemStack input, final ItemStack... results) {
		List<ItemStack> list = new ArrayList<>();
		Collections.addAll(list, results);
		CUTS.add(new Cut(input, Collections.unmodifiableList(list)));
	}

	/** What {@code input} can become; nothing for {@code null} and for most items. */
	public static List<ItemStack> of(final ItemStack input) {
		if (input != null) {
			for (Cut cut : CUTS) {
				if (cut.input.isItemEqual(input)) {
					return cut.results;
				}
			}
		}
		return Collections.emptyList();
	}

	private static final class Cut {
		private final ItemStack input;
		private final List<ItemStack> results;

		private Cut(final ItemStack input, final List<ItemStack> results) {
			this.input = input;
			this.results = results;
		}
	}
}
