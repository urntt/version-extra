package com.urntt.versionextra.projectile;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** A block that does something when an arrow or something else that flies hits it. */
public interface Hittable {
	/** Called on the server only. */
	void onHit(World world, BlockPos pos, IBlockState state, Entity projectile);
}
