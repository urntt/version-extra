package com.urntt.versionextra.projectile;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;

/** Tells blocks what hit them. */
public final class BlockHits {
	private BlockHits() {
	}

	public static void hit(final Entity projectile, final MovingObjectPosition target) {
		if (target != null && target.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
			hit(projectile, target.getBlockPos());
		}
	}

	public static void hit(final Entity projectile, final BlockPos pos) {
		if (!projectile.worldObj.isRemote) {
			IBlockState state = projectile.worldObj.getBlockState(pos);
			if (state.getBlock() instanceof Hittable) {
				((Hittable) state.getBlock()).onHit(projectile.worldObj, pos, state, projectile);
			}
		}
	}
}
