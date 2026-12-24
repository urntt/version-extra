package com.urntt.versionextra.brewing;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Dragon's breath, which makes splash potions linger. */
public final class ItemDragonBreath extends Item {
	public ItemDragonBreath() {
		this.setContainerItem(Items.glass_bottle);
		this.setCreativeTab(CreativeTabs.tabBrewing);
	}

	/** 1.8.9's brewing stands put the empty bottle in the place of all that is there, so only of the last one. */
	@Override
	public boolean hasContainerItem(final ItemStack stack) {
		return stack.stackSize == 1;
	}

	@Override
	public EnumRarity getRarity(final ItemStack stack) {
		return EnumRarity.UNCOMMON;
	}
}
