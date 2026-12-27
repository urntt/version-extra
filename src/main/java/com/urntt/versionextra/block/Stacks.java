package com.urntt.versionextra.block;

import java.util.Arrays;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

/** Saves the slots of something that holds items the way chests do. */
public final class Stacks {
	public static final String ITEMS = "Items";
	private static final String SLOT = "Slot";
	private static final int UNSIGNED = 0xFF;

	private Stacks() {
	}

	/** Replaces what is in {@code stacks}. */
	public static void read(final NBTTagCompound tag, final ItemStack[] stacks) {
		Arrays.fill(stacks, null);
		NBTTagList items = tag.getTagList(ITEMS, Constants.NBT.TAG_COMPOUND);
		for (int index = 0; index < items.tagCount(); index++) {
			NBTTagCompound item = items.getCompoundTagAt(index);
			int slot = item.getByte(SLOT) & UNSIGNED;
			if (slot < stacks.length) {
				stacks[slot] = ItemStack.loadItemStackFromNBT(item);
			}
		}
	}

	public static void write(final NBTTagCompound tag, final ItemStack[] stacks) {
		NBTTagList items = new NBTTagList();
		for (int slot = 0; slot < stacks.length; slot++) {
			if (stacks[slot] != null) {
				NBTTagCompound item = new NBTTagCompound();
				item.setByte(SLOT, (byte) slot);
				stacks[slot].writeToNBT(item);
				items.appendTag(item);
			}
		}
		tag.setTag(ITEMS, items);
	}
}
