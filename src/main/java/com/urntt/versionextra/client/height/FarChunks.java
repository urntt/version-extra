package com.urntt.versionextra.client.height;

import com.urntt.versionextra.height.HeightRange;
import com.urntt.versionextra.height.Sections;
import net.minecraft.util.BlockPos;

/**
 * How the sections of a newer server's chunks that 1.8.9 has no place for come through ViaForge, which only translates 16
 * of them: as a chunk of their own that is far outside of every world. The eight sections below 0 are its lower half, and
 * the eight above 255 its upper one.
 */
public final class FarChunks {
	/** The sections that a far chunk has room for, and so how far down and up the worlds of newer servers can go. */
	public static final int COUNT = 16;

	private static final int HALF = COUNT / 2;
	private static final int OLD_COUNT = HeightRange.OLD.top() >> Sections.BITS;
	/** In chunks, half of the numbers that a packed position has room for, so that no real position is unpacked from a far one. */
	private static final int HALF_WORLD = 1 << 21;
	/** More than all of them, so that the numbers of far chunks are different from those of all real ones. */
	private static final int DISTANCE = 3 * HALF_WORLD;
	private static final int WORLD_BITS = 26;

	private FarChunks() {
	}

	/**
	 * The part of the heights from {@code bottom} to below {@code top} that the client can have. OptiFine looks at two sections
	 * at a time, always at the same ones, so there have to be both at the bottom.
	 */
	public static HeightRange limit(final int bottom, final int top) {
		int lowest = Math.max(bottom, section(0) << Sections.BITS);
		return new HeightRange(Math.floorDiv(lowest, 2 * Sections.SIZE) * 2 * Sections.SIZE, Math.min(top, section(COUNT - 1) + 1 << Sections.BITS));
	}

	/** The number of the section that is at {@code index} of a far chunk. */
	public static int section(final int index) {
		return index < HALF ? index - HALF : index - HALF + OLD_COUNT;
	}

	/** Where a far chunk has the section with the number {@code section}, or -1 if it is not one of its sections. */
	public static int index(final int section) {
		int index = section < 0 ? section + HALF : section - OLD_COUNT + HALF;
		return index >= 0 && index < COUNT && section(index) == section ? index : -1;
	}

	/** Where the chunk that is at {@code chunkX} has its far one. */
	public static int far(final int chunkX) {
		return chunkX + DISTANCE;
	}

	/** Where the chunk is whose far one is at {@code farX}. */
	public static int near(final int farX) {
		return farX - DISTANCE;
	}

	public static boolean isFar(final int chunkX) {
		return chunkX >= DISTANCE - HALF_WORLD;
	}

	/** The place in the world of a block of a far chunk, whose position lost its highest bits on the way. */
	public static BlockPos near(final BlockPos far) {
		int shift = Integer.SIZE - WORLD_BITS;
		int x = far.getX() - (DISTANCE << Sections.BITS) << shift >> shift;
		int section = section(far.getY() >> Sections.BITS & COUNT - 1);
		return new BlockPos(x, (section << Sections.BITS) + (far.getY() & Sections.SIZE - 1), far.getZ());
	}
}
