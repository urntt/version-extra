package com.urntt.versionextra.block;

import net.minecraft.item.EnumDyeColor;

/** The colors of blocks and items. */
public final class Dyes {
	private Dyes() {
	}

	/** What 26.4.1 calls {@code color}: 1.8.9 calls light gray silver. */
	public static String newerName(final EnumDyeColor color) {
		return color == EnumDyeColor.SILVER ? "light_gray" : color.getName();
	}
}
