package com.urntt.versionextra.amethyst;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.block.Pushed;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/** Amethyst on which buds grow. It breaks when a piston pushes it, and nobody can pick it up. */
public final class BlockBuddingAmethyst extends BlockAmethyst {
	/** Something grows in one of so many random ticks. */
	private static final int CHANCE = 5;

	public BlockBuddingAmethyst() {
		this.setTickRandomly(true);
	}

	@Override
	public void updateTick(final World world, final BlockPos pos, final IBlockState state, final Random random) {
		if (world.isRemote || random.nextInt(CHANCE) != 0) {
			return;
		}
		EnumFacing side = EnumFacing.values()[random.nextInt(EnumFacing.values().length)];
		BlockPos place = pos.offset(side);
		if (!world.isBlockLoaded(place)) {
			return;
		}
		Block grown = next(world, place, side);
		if (grown != null) {
			world.setBlockState(place, grown.getDefaultState().withProperty(BlockAmethystCluster.FACING, side));
		}
	}

	/** What grows at {@code place}, on the {@code side} of the budding amethyst, or {@code null}. */
	private static Block next(final World world, final BlockPos place, final EnumFacing side) {
		if (world.isAirBlock(place)) {
			return ExtraBlocks.SMALL_AMETHYST_BUD;
		}
		IBlockState there = world.getBlockState(place);
		if (!(there.getBlock() instanceof BlockAmethystCluster) || there.getValue(BlockAmethystCluster.FACING) != side) {
			return null;
		}
		if (there.getBlock() == ExtraBlocks.SMALL_AMETHYST_BUD) {
			return ExtraBlocks.MEDIUM_AMETHYST_BUD;
		}
		if (there.getBlock() == ExtraBlocks.MEDIUM_AMETHYST_BUD) {
			return ExtraBlocks.LARGE_AMETHYST_BUD;
		}
		return there.getBlock() == ExtraBlocks.LARGE_AMETHYST_BUD ? ExtraBlocks.AMETHYST_CLUSTER : null;
	}

	@Override
	public Item getItemDropped(final IBlockState state, final Random random, final int fortune) {
		return null;
	}

	@Override
	public boolean canSilkHarvest(final World world, final BlockPos pos, final IBlockState state, final EntityPlayer player) {
		return false;
	}

	@Override
	public int getMobilityFlag() {
		return Pushed.BREAKS;
	}
}
