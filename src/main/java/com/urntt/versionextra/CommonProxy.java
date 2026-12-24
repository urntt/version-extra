package com.urntt.versionextra;

import net.minecraft.inventory.Container;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** What only happens on one side: nothing on a dedicated server. */
public class CommonProxy {
	public void preInit() {
	}

	public void init() {
	}

	/** The screen that shows {@code window}. Only clients open some. */
	public Object createScreen(final Container window) {
		return null;
	}

	/** Called on a network thread when the server lets the player not use {@code item} for {@code ticks}. */
	public void startCooldown(final Item item, final int ticks) {
	}

	/** Called on a network thread when something in the hand of an entity broke. */
	public void showBrokenItem(final int entityId, final ItemStack stack) {
	}

	/** Called on a network thread when a totem saved an entity. */
	public void showTotem(final int entityId) {
	}
}
