package com.urntt.versionextra.spear;

import net.minecraft.entity.player.EntityPlayer;

/** Added to everyone who can swing an arm, and tells whether that stabs with a spear. */
public interface Stabbing {
	/** Whether the arm that swings, or swung last, does so with a spear. */
	boolean versionextra$stabs();

	static boolean isBy(final EntityPlayer player) {
		return ((Stabbing) player).versionextra$stabs();
	}
}
