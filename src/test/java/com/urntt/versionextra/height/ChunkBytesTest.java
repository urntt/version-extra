package com.urntt.versionextra.height;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

class ChunkBytesTest {
	@Test
	void onlyNewHeightsNeedMore() {
		assertFalse(ChunkBytes.needsMore(0));
		assertFalse(ChunkBytes.needsMore(0xFFFF));
		assertTrue(ChunkBytes.needsMore(1 << 16));
		assertTrue(ChunkBytes.needsMore(1 << 23 | 1));
	}

	@Test
	void theFlagKeepsItsValueAndSaysThatThereIsMore() {
		for (boolean flag : new boolean[] {false, true}) {
			PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
			buffer.writeInt(7);
			ChunkBytes.writeFlag(buffer, flag);
			assertTrue(ChunkBytes.hasMore(buffer, 4));
			assertEquals(7, buffer.readInt());
			assertEquals(flag, ChunkBytes.readFlag(buffer));
		}
	}

	@Test
	void whatTheGameWritesHasNoMore() {
		for (boolean flag : new boolean[] {false, true}) {
			PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
			buffer.writeInt(-1);
			buffer.writeBoolean(flag);
			assertFalse(ChunkBytes.hasMore(buffer, 4));
			assertEquals(5, buffer.readableBytes());
		}
	}

	@Test
	void aNegativeShortIsSixteenSections() {
		assertEquals(0xFFFF, ChunkBytes.onlyOld((short) 0xFFFF));
		assertEquals(0x8001, ChunkBytes.onlyOld((short) 0x8001));
		assertEquals(3, ChunkBytes.onlyOld(3));
	}
}
