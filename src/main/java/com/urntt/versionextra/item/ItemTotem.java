package com.urntt.versionextra.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** The totem of undying. {@link com.urntt.versionextra.totem.Totem} lets it save who holds it. */
public final class ItemTotem extends Item {
	ItemTotem() {
		this.setMaxStackSize(1);
		this.setCreativeTab(CreativeTabs.tabCombat);
	}

	@Override
	public EnumRarity getRarity(final ItemStack stack) {
		return EnumRarity.UNCOMMON;
	}
}
