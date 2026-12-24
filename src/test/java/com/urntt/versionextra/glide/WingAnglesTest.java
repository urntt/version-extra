package com.urntt.versionextra.glide;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import net.minecraft.util.Vec3;
import org.junit.jupiter.api.Test;

/** The expected angles come from the newer game itself. */
class WingAnglesTest {
	private static final float PRECISION = 2.0E-6F;

	@Test
	void wingsOfSomeoneWhoSneaksRise() {
		expect(null, true, new float[][] {{0.209440F, 0.026180F, -0.235619F}, {0.580797F, 0.072600F, -0.653396F}, {0.698116F, 0.087264F, -0.785380F}});
	}

	@Test
	void wingsSpreadWhenFlyingAhead() {
		expect(new Vec3(0.0, 0.1, 1.0), false,
				new float[][] {{0.104720F, 0.0F, -0.471239F}, {0.290398F, 0.0F, -1.306792F}, {0.349058F, 0.0F, -1.570761F}});
	}

	@Test
	void wingsFoldWhenFallingDown() {
		expect(new Vec3(0.0, -1.0, 0.0), false,
				new float[][] {{0.078540F, 0.0F, -0.078540F}, {0.217799F, 0.0F, -0.217799F}, {0.261793F, 0.0F, -0.261793F}});
	}

	@Test
	void wingsAreHalfSpreadOnASlope() {
		expect(new Vec3(0.3, -0.4, 0.0), true,
				new float[][] {{0.085987F, 0.0F, -0.190246F}, {0.238450F, 0.0F, -0.527572F}, {0.286617F, 0.0F, -0.634140F}});
	}

	/** Compares the wings after 1, 5, and 30 ticks. */
	private static void expect(final Vec3 movement, final boolean sneaking, final float[][] expected) {
		WingAngles angles = new WingAngles();
		int row = 0;
		for (int tick = 1; tick <= 30; tick++) {
			float[] before = angles(angles, 1.0F);
			angles.tick(movement, sneaking);
			assertArrayEquals(before, angles(angles, 0.0F), "the wings should move from where they were");
			if (tick == 1 || tick == 5 || tick == 30) {
				assertArrayEquals(expected[row++], angles(angles, 1.0F), PRECISION, "after " + tick + " ticks");
			}
		}
	}

	private static float[] angles(final WingAngles angles, final float partialTicks) {
		return new float[] {angles.pitch(partialTicks), angles.yaw(partialTicks), angles.roll(partialTicks)};
	}
}
