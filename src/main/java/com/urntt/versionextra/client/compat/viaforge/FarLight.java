package com.urntt.versionextra.client.compat.viaforge;

import com.urntt.versionextra.client.height.FarChunks;
import com.viaversion.viaversion.api.connection.StorableObject;
import com.viaversion.viaversion.api.protocol.packet.PacketWrapper;
import com.viaversion.viaversion.api.type.Types;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The light that a server sent last, which is that of the chunk that it sends next, and the far chunks that the client got. */
final class FarLight implements StorableObject {
	/** The light also covers one section below the chunk and one above it. */
	private static final int BELOW = 1;

	private final Set<Long> sent = new HashSet<>();
	private int chunkX;
	private int chunkZ;
	/** Whose light it is until the next chunk comes. */
	private boolean isThere;
	private Kind sky;
	private Kind block;

	/** Remembers what {@code light}, a packet of 1.17, says, and leaves it as it is. */
	void remember(final PacketWrapper light) {
		this.chunkX = light.passthrough(Types.VAR_INT);
		this.chunkZ = light.passthrough(Types.VAR_INT);
		light.passthrough(Types.BOOLEAN);
		BitSet skySections = BitSet.valueOf(light.passthrough(Types.LONG_ARRAY_PRIMITIVE));
		BitSet blockSections = BitSet.valueOf(light.passthrough(Types.LONG_ARRAY_PRIMITIVE));
		BitSet noSky = BitSet.valueOf(light.passthrough(Types.LONG_ARRAY_PRIMITIVE));
		BitSet noBlock = BitSet.valueOf(light.passthrough(Types.LONG_ARRAY_PRIMITIVE));
		this.sky = new Kind(skySections, noSky, light);
		this.block = new Kind(blockSections, noBlock, light);
		this.isThere = true;
		light.resetReader();
	}

	/**
	 * Writes the light of the far chunk at {@code x} and {@code z} to {@code light}, a packet of 1.16.4.
	 *
	 * @param lowest the number of the world's lowest section
	 * @return whether the light of the chunk is known
	 */
	boolean write(final PacketWrapper light, final int x, final int z, final int lowest) {
		if (!this.isThere || this.chunkX != x || this.chunkZ != z) {
			return false;
		}
		light.write(Types.VAR_INT, FarChunks.far(x));
		light.write(Types.VAR_INT, z);
		light.write(Types.BOOLEAN, true);
		light.write(Types.VAR_INT, mask(this.sky.lit, lowest));
		light.write(Types.VAR_INT, mask(this.block.lit, lowest));
		light.write(Types.VAR_INT, mask(this.sky.dark, lowest));
		light.write(Types.VAR_INT, mask(this.block.dark, lowest));
		this.sky.write(light, lowest);
		this.block.write(light, lowest);
		return true;
	}

	/** Which sections of the far chunk are among {@code sections}. */
	private static int mask(final BitSet sections, final int lowest) {
		int mask = 0;
		for (int index = 0; index < FarChunks.COUNT; index++) {
			int section = FarChunks.section(index) - lowest + BELOW;
			mask |= section >= BELOW && sections.get(section) ? 1 << index + BELOW : 0;
		}
		return mask;
	}

	void setSent(final int x, final int z) {
		this.sent.add(key(x, z));
	}

	/** Whether the client got a far chunk for this one, which it does not have any more after this. */
	boolean forget(final int x, final int z) {
		return this.sent.remove(key(x, z));
	}

	void clear() {
		this.sent.clear();
		this.isThere = false;
	}

	private static long key(final int x, final int z) {
		return (long) x << Integer.SIZE | z & 0xFFFFFFFFL;
	}

	/** The light of the sky or of blocks. */
	private static final class Kind {
		private final BitSet lit;
		private final BitSet dark;
		private final List<byte[]> light = new ArrayList<>();

		private Kind(final BitSet lit, final BitSet dark, final PacketWrapper packet) {
			this.lit = lit;
			this.dark = dark;
			int count = packet.passthrough(Types.VAR_INT);
			for (int i = 0; i < count; i++) {
				this.light.add(packet.passthrough(Types.BYTE_ARRAY_PRIMITIVE));
			}
		}

		private void write(final PacketWrapper packet, final int lowest) {
			for (int index = 0; index < FarChunks.COUNT; index++) {
				int section = FarChunks.section(index) - lowest + BELOW;
				if (section >= BELOW && this.lit.get(section)) {
					// They come in the order of the sections, without those that are left out.
					packet.write(Types.BYTE_ARRAY_PRIMITIVE, this.light.get(this.lit.get(0, section).cardinality()));
				}
			}
		}
	}
}
