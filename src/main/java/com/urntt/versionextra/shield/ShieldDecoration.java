package com.urntt.versionextra.shield;

import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/** What a banner left on a shield: its color and its patterns, in the form that 1.9 to 1.20.4 kept them. */
public final class ShieldDecoration {
	private static final String TAG = "BlockEntityTag";
	private static final String COLOR = "Base";
	private static final String PATTERNS = "Patterns";
	private static final int NUMBER = 99;
	private static final int COMPOUND = 10;

	private ShieldDecoration() {
	}

	/** The color of {@code shield}, or {@code null} for one without a banner. */
	public static EnumDyeColor color(final ItemStack shield) {
		NBTTagCompound tag = shield.getSubCompound(TAG, false);
		return tag == null || !tag.hasKey(COLOR, NUMBER) ? null : EnumDyeColor.byDyeDamage(tag.getInteger(COLOR));
	}

	/** The patterns of {@code shield}, each with a color, from the lowest to the highest. */
	public static NBTTagList patterns(final ItemStack shield) {
		NBTTagCompound tag = shield.getSubCompound(TAG, false);
		return tag == null ? new NBTTagList() : tag.getTagList(PATTERNS, COMPOUND);
	}

	/** A copy of {@code shield} with the color and the patterns of {@code banner}. */
	static ItemStack decorate(final ItemStack shield, final ItemStack banner, final EnumDyeColor color) {
		NBTTagCompound tag = new NBTTagCompound();
		tag.setInteger(COLOR, color.getDyeDamage());
		tag.setTag(PATTERNS, patterns(banner).copy());
		ItemStack decorated = shield.copy();
		decorated.stackSize = 1;
		decorated.setTagInfo(TAG, tag);
		return decorated;
	}
}
