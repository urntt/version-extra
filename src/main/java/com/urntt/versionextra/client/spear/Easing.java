package com.urntt.versionextra.client.spear;

import net.minecraft.util.MathHelper;

/** How the parts of an animation start and end ({@code Ease}). All go from 0 to 1, some a bit further in between. */
final class Easing {
	private static final float PI = (float) Math.PI;
	private static final float ELASTIC_WAVE = PI * 4.0F / 9.0F;
	private static final float BACK = 1.70158F;
	private static final float BACK_BOTH = 2.5949094F;

	private Easing() {
	}

	/** How much of the time from {@code start} to {@code end} is over. */
	static float progress(final float time, final float start, final float end) {
		return Math.min(Math.max((time - start) / (end - start), 0.0F), 1.0F);
	}

	static float inQuad(final float x) {
		return x * x;
	}

	static float outCubic(final float x) {
		return 1.0F - (1.0F - x) * (1.0F - x) * (1.0F - x);
	}

	static float outQuart(final float x) {
		float left = (1.0F - x) * (1.0F - x);
		return 1.0F - left * left;
	}

	static float inOutSine(final float x) {
		return (1.0F - MathHelper.cos(PI * x)) / 2.0F;
	}

	static float inOutExpo(final float x) {
		if (x == 0.0F || x == 1.0F) {
			return x;
		}
		return (float) (x < 0.5F ? Math.pow(2.0, 20.0 * x - 10.0) / 2.0 : 1.0 - Math.pow(2.0, 10.0 - 20.0 * x) / 2.0);
	}

	static float inOutElastic(final float x) {
		if (x == 0.0F || x == 1.0F) {
			return x;
		}
		double wave = Math.sin((20.0 * x - 11.125) * ELASTIC_WAVE) / 2.0;
		return (float) (x < 0.5F ? -Math.pow(2.0, 20.0 * x - 10.0) * wave : 1.0 + Math.pow(2.0, 10.0 - 20.0 * x) * wave);
	}

	static float inCirc(final float x) {
		return (float) (1.0 - Math.sqrt(1.0F - x * x));
	}

	static float outCirc(final float x) {
		return (float) Math.sqrt(1.0F - (x - 1.0F) * (x - 1.0F));
	}

	static float outBack(final float x) {
		float left = x - 1.0F;
		return 1.0F + left * left * ((BACK + 1.0F) * left + BACK);
	}

	static float inOutBack(final float x) {
		if (x < 0.5F) {
			return 2.0F * x * x * ((BACK_BOTH + 1.0F) * 2.0F * x - BACK_BOTH);
		}
		float left = 2.0F * x - 2.0F;
		return 1.0F + left * left * ((BACK_BOTH + 1.0F) * left + BACK_BOTH) / 2.0F;
	}
}
