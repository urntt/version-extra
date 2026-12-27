package com.urntt.versionextra.arrow;

import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.item.ExtraItems;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/** The arrows that players shoot. */
public final class Ammunition {
	private Ammunition() {
	}

	/** What {@code player} shoots next: what is in the offhand, or else the first of the inventory ({@code Player.getProjectile}). */
	public static ItemStack next(final EntityPlayer player) {
		ItemStack offhand = Hands.get().offhand(player);
		if (isArrow(offhand)) {
			return offhand;
		}
		for (ItemStack stack : player.inventory.mainInventory) {
			if (isArrow(stack)) {
				return stack;
			}
		}
		return null;
	}

	/** The same for a crossbow, which also shoots firework rockets, but only those in a hand. */
	public static ItemStack nextForCrossbow(final EntityPlayer player) {
		for (ItemStack held : new ItemStack[] {Hands.get().offhand(player), player.inventory.getCurrentItem()}) {
			if (isArrow(held) || held != null && held.getItem() == Items.fireworks) {
				return held;
			}
		}
		ItemStack next = next(player);
		return next == null && player.capabilities.isCreativeMode ? new ItemStack(Items.arrow) : next;
	}

	private static boolean isArrow(final ItemStack stack) {
		return stack != null && (stack.getItem() == Items.arrow || isSpectral(stack));
	}

	public static boolean isSpectral(final ItemStack stack) {
		return stack != null && stack.getItem() == ExtraItems.SPECTRAL_ARROW;
	}

	/** Takes one off {@code stack}, which is what {@link #next} or {@link #nextForCrossbow} told. */
	public static void use(final EntityPlayer player, final ItemStack stack) {
		if (--stack.stackSize > 0) {
			return;
		}
		if (stack == Hands.get().offhand(player)) {
			Hands.get().setOffhand(player, null);
			return;
		}
		ItemStack[] slots = player.inventory.mainInventory;
		for (int slot = 0; slot < slots.length; slot++) {
			if (slots[slot] == stack) {
				slots[slot] = null;
			}
		}
	}
}
