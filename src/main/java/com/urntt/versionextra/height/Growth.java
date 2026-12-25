package com.urntt.versionextra.height;

import net.minecraft.world.World;

/**
 * Tells trees that grow from saplings, and huge mushrooms that grow from small ones, from those that the world is made
 * with. Only the former may use the new heights, as the mod does not change how worlds are made.
 */
public final class Growth {
	private static final ThreadLocal<Boolean> GROWS = ThreadLocal.withInitial(() -> false);

	private Growth() {
	}

	public static void begin() {
		GROWS.set(true);
	}

	public static void end() {
		GROWS.set(false);
	}

	/** The lowest height that has a place for what grows in {@code world}. */
	public static int bottom(final World world) {
		return GROWS.get() ? Heights.bottom(world) : HeightRange.OLD.bottom();
	}

	/** The height above the highest one that has a place for what grows in {@code world}. */
	public static int top(final World world) {
		return GROWS.get() ? Heights.top(world) : HeightRange.OLD.top();
	}
}
