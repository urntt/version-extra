package com.urntt.versionextra.mace;

import com.urntt.versionextra.enchantment.EnchantableWeapon;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.item.ItemMeleeWeapon;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;

/** A slow weapon that hits the harder the deeper its holder falls: see {@link Smash}. */
public final class ItemMace extends ItemMeleeWeapon implements EnchantableWeapon {
	/** What it adds to the damage of an empty hand. */
	public static final double DAMAGE = 5.0;
	/** By how many attacks a second it is slower than an empty hand. */
	public static final double SLOWER = 3.4;
	private static final int USES = 500;
	private static final int ENCHANTABILITY = 15;

	public ItemMace() {
		super(DAMAGE, USES, ENCHANTABILITY);
		// As with a sword, its picture points forwards in either hand; spears and tridents have places for each.
		this.setFull3D();
	}

	/** Called on the server for whoever took damage. */
	@Override
	public boolean hitEntity(final ItemStack stack, final EntityLivingBase target, final EntityLivingBase attacker) {
		if (attacker instanceof EntityPlayerMP && Smash.isPossible(attacker)) {
			Smash.strike((EntityPlayerMP) attacker, stack, target);
		}
		return super.hitEntity(stack, target, attacker);
	}

	@Override
	public boolean getIsRepairable(final ItemStack stack, final ItemStack material) {
		return material.getItem() == ExtraItems.BREEZE_ROD;
	}

	@Override
	public boolean takes(final Enchantment enchantment, final boolean isAtTable) {
		return !isAtTable && (enchantment == Enchantment.smite || enchantment == Enchantment.baneOfArthropods
				|| enchantment == Enchantment.fireAspect);
	}

	@Override
	public EnumRarity getRarity(final ItemStack stack) {
		return EnumRarity.EPIC;
	}
}
