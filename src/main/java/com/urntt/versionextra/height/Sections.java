package com.urntt.versionextra.height;

import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/** Counts the 16 blocks high sections of chunks. Those below 0 come after all others in a chunk's lists. */
public final class Sections {
	public static final int SIZE = 16;
	/** By how much to shift a height for its section. */
	public static final int BITS = 4;

	private static final int FULL_LIGHT = 15;

	private Sections() {
	}

	/** How many sections the chunks of {@code world} have. */
	public static int count(final World world) {
		return Heights.top(world) - Heights.bottom(world) >> BITS;
	}

	/** How many sections of {@code chunk} there are to send at most. */
	public static int countFilled(final Chunk chunk) {
		int count = 0;
		for (ExtendedBlockStorage section : chunk.getBlockStorageArray()) {
			count += section == null ? 0 : 1;
		}
		return count;
	}

	/** Where in the lists of the chunks of {@code world} the section with the number {@code section} is. Those outside have no valid place. */
	public static int index(final World world, final int section) {
		return section < 0 && section >= Heights.bottom(world) >> BITS ? section + count(world) : section;
	}

	/** The lowest height of the section at {@code index} of these lists. */
	public static int lowest(final World world, final int index) {
		return index >= Heights.top(world) >> BITS ? index - count(world) << BITS : index << BITS;
	}

	/** The lowest height of the sections below 0 of {@code chunk} that have blocks, or 0. */
	public static int lowestFilled(final Chunk chunk) {
		int lowest = 0;
		for (ExtendedBlockStorage section : chunk.getBlockStorageArray()) {
			if (section != null && !section.isEmpty()) {
				lowest = Math.min(lowest, section.getYLocation());
			}
		}
		return lowest;
	}

	/** Whether {@code section} is at the new heights, and its light is not what clients take for granted without it. */
	public static boolean hasOwnLight(final Chunk chunk, final ExtendedBlockStorage section) {
		int lowest = section.getYLocation();
		if (lowest >= HeightRange.OLD.bottom() && lowest < HeightRange.OLD.top()) {
			return false;
		}
		for (byte light : section.getBlocklightArray().getData()) {
			if (light != 0) {
				return true;
			}
		}
		if (section.getSkylightArray() == null) {
			return false;
		}
		for (int i = 0; i < SIZE * SIZE * SIZE; i++) {
			int x = i & SIZE - 1;
			int z = i >> BITS & SIZE - 1;
			int y = i >> 2 * BITS;
			if (section.getExtSkylightValue(x, y, z) != (lowest + y >= chunk.getHeightValue(x, z) ? FULL_LIGHT : 0)) {
				return true;
			}
		}
		return false;
	}
}
