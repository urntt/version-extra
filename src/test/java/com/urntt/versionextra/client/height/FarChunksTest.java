package com.urntt.versionextra.client.height;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.versionextra.height.HeightRange;
import net.minecraft.util.BlockPos;
import org.junit.jupiter.api.Test;

class FarChunksTest {
	/** The chunks at the borders of the largest world, and some between them. */
	private static final int[] CHUNKS = {-1875001, -1000, -1, 0, 7, 1875001};

	@Test
	void sectionsBelowAndAboveTheOldOnesHaveAPlace() {
		assertEquals(-8, FarChunks.section(0));
		assertEquals(-1, FarChunks.section(7));
		assertEquals(16, FarChunks.section(8));
		assertEquals(23, FarChunks.section(15));
		for (int index = 0; index < FarChunks.COUNT; index++) {
			assertEquals(index, FarChunks.index(FarChunks.section(index)));
		}
	}

	@Test
	void otherSectionsHaveNone() {
		for (int section : new int[] {-100, -9, 0, 1, 15, 24, 100}) {
			assertEquals(-1, FarChunks.index(section), "section " + section);
		}
	}

	@Test
	void farChunksAreApartFromAllOthers() {
		for (int chunk : CHUNKS) {
			assertFalse(FarChunks.isFar(chunk));
			assertTrue(FarChunks.isFar(FarChunks.far(chunk)));
			assertEquals(chunk, FarChunks.near(FarChunks.far(chunk)));
		}
	}

	@Test
	void packedPositionsLeadBackToTheBlock() {
		for (int chunk : CHUNKS) {
			for (BlockPos pos : new BlockPos[] {new BlockPos(chunk * 16 + 3, -128, -9), new BlockPos(chunk * 16, -1, 40), new BlockPos(chunk * 16 + 15, 256, 0),
					new BlockPos(chunk * 16 + 8, 383, 5)}) {
				BlockPos far = new BlockPos(pos.getX() + FarChunks.far(0) * 16, FarChunks.index(pos.getY() >> 4) * 16 + (pos.getY() & 15), pos.getZ());
				assertEquals(pos, FarChunks.near(BlockPos.fromLong(far.toLong())));
			}
		}
	}

	@Test
	void worldsGoAsFarAsTheClientHasRoom() {
		assertEquals("-64 320", text(FarChunks.limit(-64, 320)));
		assertEquals("0 256", text(FarChunks.limit(0, 256)));
		assertEquals("-96 256", text(FarChunks.limit(-80, 256)));
		assertEquals("-128 384", text(FarChunks.limit(-2032, 2032)));
	}

	private static String text(final HeightRange heights) {
		return heights.bottom() + " " + heights.top();
	}
}
