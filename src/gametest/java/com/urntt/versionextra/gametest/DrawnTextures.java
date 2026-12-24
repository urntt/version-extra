package com.urntt.versionextra.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.ResourceLocation;

/** Records which textures the game draws with. */
public final class DrawnTextures {
	private static List<String> recorded;

	private DrawnTextures() {
	}

	/** The paths of the textures that {@code draw} takes, in its order. */
	static List<String> of(final Runnable draw) {
		recorded = new ArrayList<>();
		try {
			draw.run();
			return recorded;
		} finally {
			recorded = null;
		}
	}

	public static void record(final ResourceLocation texture) {
		if (recorded != null) {
			recorded.add(texture.getResourcePath());
		}
	}
}
