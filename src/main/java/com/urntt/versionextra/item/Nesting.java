package com.urntt.versionextra.item;

import com.urntt.versionextra.shulker.BlockShulkerBox;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

/** Which items can be in others that hold items: all but shulker boxes ({@code canFitInsideContainerItems}). */
public final class Nesting {
	private Nesting() {
	}

	public static boolean fits(final ItemStack stack) {
		return !(Block.getBlockFromItem(stack.getItem()) instanceof BlockShulkerBox);
	}
}
