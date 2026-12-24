package com.urntt.versionextra.hand;

import com.urntt.versionextra.mixin.entity.PlayerAccessor;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** The item that a player uses. */
public final class ItemUse {
	private ItemUse() {
	}

	/** What {@code player} uses, or {@code null}. */
	public static ItemStack stack(final EntityPlayer player) {
		return ((PlayerAccessor) player).versionextra$itemInUse();
	}

	/** For how many ticks {@code player} can still use it. */
	public static int remainingTicks(final EntityPlayer player) {
		return ((PlayerAccessor) player).versionextra$itemInUseCount();
	}
}
