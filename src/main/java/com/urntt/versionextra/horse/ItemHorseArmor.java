package com.urntt.versionextra.horse;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;

/** Horse armor that 1.8.9 lacks. */
public final class ItemHorseArmor extends Item {
	private final HorseArmor kind;

	public ItemHorseArmor(final HorseArmor kind) {
		this.kind = kind;
		this.setMaxStackSize(1);
		this.setCreativeTab(CreativeTabs.tabMisc);
	}

	public HorseArmor kind() {
		return this.kind;
	}
}
