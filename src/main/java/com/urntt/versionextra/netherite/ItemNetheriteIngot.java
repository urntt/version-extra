package com.urntt.versionextra.netherite;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** The netherite ingot, which beacons also take. */
public final class ItemNetheriteIngot extends Item {
	public ItemNetheriteIngot() {
		this.setCreativeTab(CreativeTabs.tabMaterials);
	}

	@Override
	public boolean isBeaconPayment(final ItemStack stack) {
		return true;
	}
}
