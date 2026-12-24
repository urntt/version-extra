package com.urntt.versionextra.grindstone;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumFacing;

/** The shape of a grindstone ({@code GrindstoneBlock.makeShapes}): the wheel, and on each side of it a leg with the pivot. */
public final class GrindstoneShape {
	private static final double PIXEL = 1.0 / 16.0;
	/** The parts of one that stands on the floor and faces north or south, in pixels. */
	private static final double[][] STANDING = {
		{4, 4, 2, 12, 16, 14},
		{2, 0, 6, 4, 9, 10},
		{2, 7, 5, 4, 13, 11},
		{12, 0, 6, 14, 9, 10},
		{12, 7, 5, 14, 13, 11},
	};
	private static final List<List<AxisAlignedBB>> SHAPES = new ArrayList<>();

	static {
		for (AttachFace face : AttachFace.values()) {
			for (EnumFacing facing : EnumFacing.HORIZONTALS) {
				List<AxisAlignedBB> parts = new ArrayList<>();
				for (double[] part : STANDING) {
					parts.add(turn(part, face, facing));
				}
				SHAPES.add(parts);
			}
		}
	}

	private GrindstoneShape() {
	}

	/** Every part within a block of its own. */
	public static List<AxisAlignedBB> parts(final IBlockState state) {
		return SHAPES.get(state.getValue(BlockGrindstone.FACE).ordinal() * EnumFacing.HORIZONTALS.length
				+ state.getValue(BlockGrindstone.FACING).getHorizontalIndex());
	}

	static AxisAlignedBB whole(final IBlockState state) {
		AxisAlignedBB whole = null;
		for (AxisAlignedBB part : parts(state)) {
			whole = whole == null ? part : whole.union(part);
		}
		return whole;
	}

	/** Turns a part from the floor to the ceiling or to the wall behind the grindstone, and then to where it faces. */
	private static AxisAlignedBB turn(final double[] part, final AttachFace face, final EnumFacing facing) {
		double[] from = turn(part[0] * PIXEL, part[1] * PIXEL, part[2] * PIXEL, face, facing);
		double[] to = turn(part[3] * PIXEL, part[4] * PIXEL, part[5] * PIXEL, face, facing);
		return new AxisAlignedBB(from[0], from[1], from[2], to[0], to[1], to[2]);
	}

	private static double[] turn(final double x, final double y, final double z, final AttachFace face, final EnumFacing facing) {
		// Something that faces north has the wall on its south side.
		double up = face == AttachFace.FLOOR ? y : face == AttachFace.CEILING ? 1.0 - y : z;
		double back = face == AttachFace.FLOOR ? z : face == AttachFace.CEILING ? 1.0 - z : 1.0 - y;
		double across = face == AttachFace.CEILING ? 1.0 - x : x;
		switch (facing) {
			case SOUTH:
				return new double[] {1.0 - across, up, 1.0 - back};
			case WEST:
				return new double[] {back, up, 1.0 - across};
			case EAST:
				return new double[] {1.0 - back, up, across};
			default:
				return new double[] {across, up, back};
		}
	}
}
