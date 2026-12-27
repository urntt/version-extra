package com.urntt.versionextra.observer;

import com.urntt.versionextra.block.ExtraBlocks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/** Tells observers what happens beside them. 1.8.9's blocks only learn of changes that are important for redstone or plants. */
public final class Observers {
	/** A flag of {@code World.setBlockState} for changes that observers do not see, as in the newer game. 1.8.9 has none like it. */
	static final int SECRET = 16;

	private Observers() {
	}

	/** Called on the server after the block at {@code pos} changed. */
	public static void tell(final World world, final BlockPos pos, final int flags) {
		if ((flags & SECRET) != 0) {
			return;
		}
		for (EnumFacing side : EnumFacing.values()) {
			BlockPos beside = pos.offset(side);
			// Looking at a chunk that is not there would make it.
			if (world.isBlockLoaded(beside, false)) {
				IBlockState state = world.getBlockState(beside);
				if (state.getBlock() == ExtraBlocks.OBSERVER) {
					((BlockObserver) state.getBlock()).notice(world, beside, state, side.getOpposite());
				}
			}
		}
	}

	/** Called on the server when a piston has moved {@code state} to {@code pos}. */
	public static void arrive(final World world, final BlockPos pos, final IBlockState state) {
		if (state.getBlock() == ExtraBlocks.OBSERVER) {
			((BlockObserver) state.getBlock()).start(world, pos, state);
		}
	}
}
