package com.urntt.versionextra.bundle;

import com.google.common.collect.MapMaker;
import java.lang.ref.WeakReference;
import java.util.Map;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;

/**
 * Which stack in a bundle the player chose with the mouse wheel. As in the newer game, both sides know it, but it is not
 * saved, and it ends when the player points at something else.
 */
public final class BundleChoice {
	public static final int NONE = -1;
	/** By the bundle itself, whatever is in it: weak keys compare identities. */
	private static final Map<ItemStack, BundleChoice> ALL = new MapMaker().weakKeys().makeMap();

	private final WeakReference<Container> window;
	private final int index;

	private BundleChoice(final Container window, final int index) {
		this.window = new WeakReference<>(window);
		this.index = index;
	}

	/** The place of the chosen stack in {@code bundle}, or {@link #NONE}. */
	public static int of(final EntityPlayer player, final ItemStack bundle) {
		BundleChoice choice = ALL.get(bundle);
		return choice == null || choice.window.get() != player.openContainer ? NONE : choice.index;
	}

	/** Chooses the stack at {@code index}, or none if one cannot choose that. */
	public static void set(final EntityPlayer player, final ItemStack bundle, final int index) {
		if (index >= 0 && index < BundleContents.of(bundle).shownStacks()) {
			ALL.put(bundle, new BundleChoice(player.openContainer, index));
		} else {
			clear(bundle);
		}
	}

	static void clear(final ItemStack bundle) {
		ALL.remove(bundle);
	}
}
