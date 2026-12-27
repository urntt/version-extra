package com.urntt.versionextra.client.item;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

/** The item in a hand that is being drawn. 1.8.9 asks an item's model only for a stack, not for who holds it. */
public final class DrawnItem {
	private static ItemStack stack;
	private static EntityLivingBase holder;

	private DrawnItem() {
	}

	/** Called before the item is drawn. */
	public static void start(final ItemStack drawn, final EntityLivingBase whose) {
		stack = drawn;
		holder = whose;
	}

	public static void end() {
		stack = null;
		holder = null;
	}

	/** {@code null} while no item in a hand is being drawn. */
	public static ItemStack stack() {
		return stack;
	}

	/** Whoever holds it, or {@code null}. */
	public static EntityLivingBase holder() {
		return holder;
	}
}
