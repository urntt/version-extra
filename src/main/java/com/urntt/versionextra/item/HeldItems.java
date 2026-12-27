package com.urntt.versionextra.item;

import com.urntt.versionextra.bundle.BundleContents;
import com.urntt.versionextra.bundle.ItemBundle;
import com.urntt.versionextra.shulker.ItemShulkerBox;
import java.util.Collections;
import java.util.List;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;

/** The items that are in others. */
public final class HeldItems {
	private HeldItems() {
	}

	/** Those in {@code stack}, if it is something that holds items. */
	private static List<ItemStack> in(final ItemStack stack) {
		if (ItemBundle.isBundle(stack)) {
			return BundleContents.of(stack).stacks();
		}
		return stack.getItem() instanceof ItemShulkerBox ? ItemShulkerBox.contents(stack) : Collections.emptyList();
	}

	/** Drops them where {@code item} is, which is being destroyed. */
	public static void spill(final EntityItem item) {
		// Something can hit it more than once in a tick.
		if (!item.worldObj.isRemote && !item.isDead) {
			in(item.getEntityItem()).forEach(stack ->
					item.worldObj.spawnEntityInWorld(new EntityItem(item.worldObj, item.posX, item.posY, item.posZ, stack)));
		}
	}
}
