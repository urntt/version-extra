package com.urntt.versionextra.block;

import net.minecraft.block.Block;

/** What pistons do with a block, as {@link Block#getMobilityFlag()} tells them. */
public final class Pushed {
	/** They break it. */
	public static final int BREAKS = 1;
	/** They cannot move it. */
	public static final int STAYS = 2;
	/**
	 * They push it but do not pull it, and slime blocks do not take it along. 1.8.9 has no such blocks, but its pistons only
	 * pull blocks with the flag 0. {@code mixin.piston.PushOnlyMixin} does the rest.
	 */
	public static final int ONLY_PUSHED = 3;

	private Pushed() {
	}

	public static boolean isOnlyPushed(final Block block) {
		return block.getMobilityFlag() == ONLY_PUSHED;
	}
}
