package com.urntt.versionextra.hand;

import com.urntt.versionextra.bundle.ItemBundle;
import com.urntt.versionextra.crossbow.ItemCrossbow;
import com.urntt.versionextra.mixin.entity.PlayerAccessor;
import com.urntt.versionextra.shield.ShieldBlocking;
import com.urntt.versionextra.spear.ItemSpear;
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

	/**
	 * What {@code player} uses from now on instead of {@code used}, which may be another stack in their hand by now: a client
	 * gets a new one when something about it changes on the server. The newer game goes on using it if it is the same kind of item.
	 */
	public static ItemStack goOn(final EntityPlayer player, final ItemStack used) {
		if (!ShieldBlocking.isShield(used) && !ItemBundle.isBundle(used) && !ItemCrossbow.isCrossbow(used)
				&& !ItemSpear.isSpear(used)) {
			return used;
		}
		ItemStack held = Hands.get().used(player);
		return held != null && held.getItem() == used.getItem() ? held : used;
	}

	/** For how many ticks {@code player} can still use it. */
	public static int remainingTicks(final EntityPlayer player) {
		return ((PlayerAccessor) player).versionextra$itemInUseCount();
	}
}
