package com.urntt.versionextra.item;

import com.urntt.versionextra.block.ExtraBlocks;
import java.util.function.Function;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** Items that there are in sixteen colors and without one, and that can hold something, which they keep when one dyes them. */
public enum Dyeable {
	BUNDLE(ExtraItems::bundle),
	SHULKER_BOX(color -> Item.getItemFromBlock(ExtraBlocks.shulkerBox(color)));

	private final Function<EnumDyeColor, Item> items;

	Dyeable(final Function<EnumDyeColor, Item> items) {
		this.items = items;
	}

	/** The one of {@code color}, or that without one for {@code null}. */
	public Item item(final EnumDyeColor color) {
		return this.items.apply(color);
	}

	/** Which of these {@code stack} is, or {@code null}. */
	public static Dyeable of(final ItemStack stack) {
		for (Dyeable kind : values()) {
			if (stack.getItem() == kind.item(null)) {
				return kind;
			}
			for (EnumDyeColor color : EnumDyeColor.values()) {
				if (stack.getItem() == kind.item(color)) {
					return kind;
				}
			}
		}
		return null;
	}

	/** The same as {@code stack}, with everything in it, in another color. */
	public ItemStack withColor(final ItemStack stack, final EnumDyeColor color) {
		ItemStack dyed = new ItemStack(this.item(color));
		if (stack.hasTagCompound()) {
			dyed.setTagCompound((NBTTagCompound) stack.getTagCompound().copy());
		}
		return dyed;
	}
}
