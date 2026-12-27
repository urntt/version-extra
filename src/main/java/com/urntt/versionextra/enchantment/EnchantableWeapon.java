package com.urntt.versionextra.enchantment;

import net.minecraft.enchantment.Enchantment;

/** A weapon that takes some of 1.8.9's enchantments although it is none of the kinds that 1.8.9 knows. */
public interface EnchantableWeapon {
	/** Whether it takes {@code enchantment} from an enchanting table, or if not {@code isAtTable}, from a book at an anvil. */
	boolean takes(Enchantment enchantment, boolean isAtTable);
}
