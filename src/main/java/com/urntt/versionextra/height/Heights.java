package com.urntt.versionextra.height;

import net.minecraft.world.World;

/** Tells how far down and up a world goes, in the ways that 1.8.9's code asks for it. */
public final class Heights {
	private static final int OUTSIDE = -1;

	private Heights() {
	}

	public static int bottom(final World world) {
		return ((TallWorld) world).versionextra$bottom();
	}

	/** The height above the highest one that has blocks. */
	public static int top(final World world) {
		return ((TallWorld) world).versionextra$top();
	}

	public static boolean isTall(final World world) {
		return bottom(world) != HeightRange.OLD.bottom() || top(world) != HeightRange.OLD.top();
	}

	public static boolean isInside(final World world, final int y) {
		return y >= bottom(world) && y < top(world);
	}

	/** What to compare with 0 where the game asks how far above the bottom {@code y} is. */
	public static int fromBottom(final World world, final int y) {
		return y - bottom(world);
	}

	/** 0 for the lowest height, less below it, and {@code y} where the old and the new top differ, for checks of both ends. */
	public static int edge(final World world, final int y) {
		return y > 0 ? y : Math.min(fromBottom(world, y), 1);
	}

	/** A height that is between 0 and 255 if {@code y} is in the world, for checks that only want to know that. */
	public static int asOld(final World world, final int y) {
		return isInside(world, y) ? HeightRange.OLD.bottom() : OUTSIDE;
	}

	/**
	 * The height by which a chunk keeps what is at {@code y}: what is below 0 comes after everything else, so that what was
	 * there before stays where the game and other mods look for it.
	 */
	public static int stored(final World world, final int y) {
		int bottom = bottom(world);
		int top = top(world);
		if (y < bottom || y >= top) {
			return OUTSIDE;
		}
		return y < 0 ? y - bottom + top : y;
	}

	/** What the server's limit for building is in {@code world}. Servers that chose a lower one keep it. */
	public static int buildLimit(final World world, final int limit) {
		return limit == HeightRange.OLD.top() ? top(world) : limit;
	}
}
