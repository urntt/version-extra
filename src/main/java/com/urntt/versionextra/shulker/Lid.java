package com.urntt.versionextra.shulker;

import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/** The space of a shulker box and its lid ({@code Shulker.getProgressAabb}). */
final class Lid {
	/** How far the lid of an open box is out. */
	static final double HIGHEST = 0.5;
	private static final double TINY = 1.0E-6;

	private Lid() {
	}

	/** A box, beginning at 0, whose lid is {@code height} out to {@code side}. */
	static AxisAlignedBB box(final EnumFacing side, final double height) {
		return new AxisAlignedBB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0)
				.addCoord(side.getFrontOffsetX() * height, side.getFrontOffsetY() * height, side.getFrontOffsetZ() * height);
	}

	/** What the lid of the box at {@code pos} passes on its way from the one height to the other. */
	static AxisAlignedBB way(final BlockPos pos, final EnumFacing side, final double from, final double to) {
		double least = Math.min(from, to);
		double most = Math.max(from, to);
		int x = side.getFrontOffsetX();
		int y = side.getFrontOffsetY();
		int z = side.getFrontOffsetZ();
		return new AxisAlignedBB(
				pos.getX() + start(x, least, most), pos.getY() + start(y, least, most), pos.getZ() + start(z, least, most),
				pos.getX() + end(x, least, most), pos.getY() + end(y, least, most), pos.getZ() + end(z, least, most));
	}

	private static double start(final int direction, final double least, final double most) {
		return direction > 0 ? 1.0 + least : direction < 0 ? -most : 0.0;
	}

	private static double end(final int direction, final double least, final double most) {
		return direction > 0 ? 1.0 + most : direction < 0 ? -least : 1.0;
	}

	/** Whether nothing is in the way of the lid. */
	static boolean hasRoom(final World world, final BlockPos pos, final EnumFacing side) {
		AxisAlignedBB way = way(pos, side, 0.0, HIGHEST).contract(TINY, TINY, TINY);
		if (!world.getCollisionBoxes(way).isEmpty()) {
			return false;
		}
		for (Entity entity : world.getEntitiesWithinAABBExcludingEntity(null, way)) {
			AxisAlignedBB solid = entity.getCollisionBoundingBox();
			if (solid != null && solid.intersectsWith(way)) {
				return false;
			}
		}
		return true;
	}
}
