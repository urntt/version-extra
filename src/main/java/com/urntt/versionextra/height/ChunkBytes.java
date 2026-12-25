package com.urntt.versionextra.height;

import net.minecraft.network.PacketBuffer;

/**
 * Writes which sections a chunk that is sent has. 1.8.9 has room for 16 bits. If more are needed, a byte in front of
 * them, which is 0 or 1 otherwise, tells so. A chunk without anything at the new heights is sent just as 1.8.9 sends it.
 */
public final class ChunkBytes {
	private static final int OLD_SECTIONS = 0xFFFF;
	private static final int MORE_SECTIONS = 2;

	private ChunkBytes() {
	}

	public static boolean needsMore(final int sections) {
		return (sections & ~OLD_SECTIONS) != 0;
	}

	public static void writeFlag(final PacketBuffer buffer, final boolean flag) {
		buffer.writeByte(MORE_SECTIONS | (flag ? 1 : 0));
	}

	/** Whether the byte that comes after {@code before} others was written with {@link #writeFlag}. Reads nothing. */
	public static boolean hasMore(final PacketBuffer buffer, final int before) {
		return (buffer.getByte(buffer.readerIndex() + before) & MORE_SECTIONS) != 0;
	}

	public static boolean readFlag(final PacketBuffer buffer) {
		return (buffer.readByte() & 1) != 0;
	}

	/** Without the bits that reading a negative short adds. */
	public static int onlyOld(final int sections) {
		return sections & OLD_SECTIONS;
	}
}
