package com.urntt.versionextra.netherite;

import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;

/** How dropped items that lava does not burn move in it ({@code ItemEntity.setUnderLavaMovement}). */
public final class LavaFloating {
	/** What 1.8.9 pulls dropped items down with. */
	public static final double GRAVITY = 0.03999999910593033;
	private static final double DRAG = 0.95;
	private static final double LIFT = 5.0E-4;
	private static final double FASTEST_LIFT = 0.06;
	/** How deep the item has to be in lava. */
	private static final double LEAST_DEPTH = 0.1;
	private static final double EDGE = 0.001;

	private LavaFloating() {
	}

	/** What to take off from the vertical speed of {@code item} in this tick instead of {@code gravity}. Also slows it down. */
	public static double gravity(final Entity item, final double gravity) {
		if (depth(item) <= LEAST_DEPTH) {
			return gravity;
		}
		item.motionX *= DRAG;
		item.motionZ *= DRAG;
		return item.motionY < FASTEST_LIFT ? -LIFT : 0.0;
	}

	/** How far the surface of the lava that {@code item} touches is above its feet. */
	private static double depth(final Entity item) {
		AxisAlignedBB box = item.getEntityBoundingBox().contract(EDGE, EDGE, EDGE);
		double depth = 0.0;
		for (BlockPos pos : BlockPos.getAllInBox(new BlockPos(box.minX, box.minY, box.minZ), new BlockPos(box.maxX, box.maxY, box.maxZ))) {
			IBlockState state = item.worldObj.getBlockState(pos);
			if (state.getBlock().getMaterial() == Material.lava) {
				boolean isCovered = item.worldObj.getBlockState(pos.up()).getBlock().getMaterial() == Material.lava;
				double height = isCovered ? 1.0 : 1.0 - BlockLiquid.getLiquidHeightPercent(state.getValue(BlockLiquid.LEVEL));
				if (pos.getY() + height >= box.minY) {
					depth = Math.max(depth, pos.getY() + height - item.getEntityBoundingBox().minY);
				}
			}
		}
		return depth;
	}
}
