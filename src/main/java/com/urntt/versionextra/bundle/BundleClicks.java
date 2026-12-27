package com.urntt.versionextra.bundle;

import com.urntt.versionextra.sound.ExtraSounds;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/** Moves items in and out of bundles by clicks in windows ({@code BundleItem}). Runs on both sides, like all clicks. */
public final class BundleClicks {
	private static final float VOLUME = 0.8F;

	private BundleClicks() {
	}

	/**
	 * What a click on {@code slot} does with a bundle there or at the cursor.
	 *
	 * @return the bundle that something happened to, or {@code null} if the click does what it does without bundles
	 */
	public static ItemStack click(final EntityPlayer player, final Slot slot, final boolean isRightClick) {
		ItemStack carried = player.inventory.getItemStack();
		ItemStack clicked = slot.getStack();
		ItemStack bundle = null;
		if (ItemBundle.isBundle(carried) && clickWith(player, carried, slot, isRightClick)) {
			bundle = carried;
		} else if (ItemBundle.isBundle(clicked) && clickOn(player, clicked, slot, isRightClick)) {
			bundle = clicked;
		}
		if (bundle != null) {
			slot.onSlotChanged();
			player.openContainer.onCraftMatrixChanged(player.inventory);
		}
		return bundle;
	}

	/** The left button picks the items in the slot up into the bundle at the cursor, and the right one puts items from it down. */
	private static boolean clickWith(final EntityPlayer player, final ItemStack bundle, final Slot slot, final boolean isRightClick) {
		if (isRightClick == slot.getHasStack()) {
			return false;
		}
		BundleContents contents = BundleContents.of(bundle);
		if (!isRightClick) {
			playInsert(player, take(player, contents, slot) > 0);
		} else {
			ItemStack stack = contents.remove(BundleChoice.of(player, bundle));
			BundleChoice.clear(bundle);
			if (stack != null) {
				if (slot.isItemValid(stack)) {
					slot.putStack(stack.splitStack(Math.min(stack.stackSize, slot.getItemStackLimit(stack))));
				}
				if (stack.stackSize > 0) {
					contents.insert(stack);
				} else {
					play(player, ExtraSounds.BUNDLE_REMOVE);
				}
			}
		}
		contents.save(bundle);
		return true;
	}

	/** Takes what fits out of {@code slot}, from which one may have to take all or nothing, as from a crafting result. */
	private static int take(final EntityPlayer player, final BundleContents contents, final Slot slot) {
		ItemStack stack = slot.getStack();
		int count = Math.min(stack.stackSize, contents.room(stack));
		if (count == 0 || !slot.canTakeStack(player) || !slot.isItemValid(stack) && count < stack.stackSize) {
			return 0;
		}
		ItemStack taken = slot.decrStackSize(count);
		if (taken == null) {
			return 0;
		}
		slot.onPickupFromSlot(player, taken);
		return contents.insert(taken);
	}

	/** The left button puts what is at the cursor into the bundle in the slot, and the right one takes something out of it. */
	private static boolean clickOn(final EntityPlayer player, final ItemStack bundle, final Slot slot, final boolean isRightClick) {
		ItemStack carried = player.inventory.getItemStack();
		if (isRightClick == (carried != null)) {
			BundleChoice.clear(bundle);
			return false;
		}
		BundleContents contents = BundleContents.of(bundle);
		boolean canChange = slot.canTakeStack(player) && slot.isItemValid(bundle);
		if (!isRightClick) {
			boolean isIn = canChange && contents.insert(carried) > 0;
			if (carried.stackSize == 0) {
				player.inventory.setItemStack(null);
			}
			playInsert(player, isIn);
		} else if (canChange) {
			ItemStack stack = contents.remove(BundleChoice.of(player, bundle));
			BundleChoice.clear(bundle);
			if (stack != null) {
				play(player, ExtraSounds.BUNDLE_REMOVE);
				player.inventory.setItemStack(stack);
			}
		}
		contents.save(bundle);
		return true;
	}

	private static void playInsert(final EntityPlayer player, final boolean isIn) {
		if (isIn) {
			play(player, ExtraSounds.BUNDLE_INSERT);
		} else {
			player.playSound(ExtraSounds.BUNDLE_REFUSE, 1.0F, 1.0F);
		}
	}

	/** The player's client plays it itself, and the server to everyone else. */
	static void play(final EntityPlayer player, final String sound) {
		player.playSound(sound, VOLUME, ExtraSounds.anyPitch(player));
	}
}
