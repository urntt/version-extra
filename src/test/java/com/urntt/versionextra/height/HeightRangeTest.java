package com.urntt.versionextra.height;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class HeightRangeTest {
	@Test
	void theNewerWorldIsLowerAndHigher() {
		assertEquals("0 to 255", HeightRange.OLD.toString());
		assertEquals("-64 to 319", HeightRange.NEWER.toString());
	}

	@Test
	void theOldHeightsAreAlwaysThere() {
		assertEquals(HeightRange.OLD, new HeightRange(64, 128));
		assertEquals(new HeightRange(-32, 256), new HeightRange(-32, 200));
		assertEquals(new HeightRange(0, 1024), new HeightRange(16, 1024));
	}

	@Test
	void rangesWithTheSameEndsAreEqual() {
		assertEquals(HeightRange.NEWER, new HeightRange(-64, 320));
		assertEquals(HeightRange.NEWER.hashCode(), new HeightRange(-64, 320).hashCode());
		assertNotEquals(HeightRange.NEWER, new HeightRange(-64, 256));
		assertNotEquals(HeightRange.NEWER, new HeightRange(0, 320));
	}
}
