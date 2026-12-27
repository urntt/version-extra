package com.urntt.versionextra.spear;

import com.urntt.versionextra.enchantment.EnchantableWeapon;
import com.urntt.versionextra.item.ItemMeleeWeapon;
import com.urntt.versionextra.trident.SpinAttack;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

/** A long weapon that stabs everyone in a line, see {@link Stab}, or that its holder holds out while they move, see {@link Charge}. */
public final class ItemSpear extends ItemMeleeWeapon implements EnchantableWeapon {
	private static final int USE_TICKS = 72000;

	private final SpearKind kind;

	public ItemSpear(final SpearKind kind) {
		super(kind.material().getDamageVsEntity(), kind.material().getMaxUses(), kind.material().getEnchantability());
		this.kind = kind;
	}

	public static boolean isSpear(final ItemStack stack) {
		return stack != null && stack.getItem() instanceof ItemSpear;
	}

	/** What {@code spear} is made of. */
	public static SpearKind kind(final ItemStack spear) {
		return ((ItemSpear) spear.getItem()).kind;
	}

	@Override
	public ItemStack onItemRightClick(final ItemStack spear, final World world, final EntityPlayer player) {
		player.setItemInUse(spear, USE_TICKS);
		// Everyone else hears the server.
		player.playSound(this.kind.useSound(), 1.0F, 1.0F);
		if (!world.isRemote) {
			Charge.start(player);
		}
		return spear;
	}

	@Override
	public int getMaxItemUseDuration(final ItemStack spear) {
		return USE_TICKS;
	}

	@Override
	public void onUsingTick(final ItemStack spear, final EntityPlayer player, final int remainingTicks) {
		if (!player.worldObj.isRemote) {
			Charge.tick(player, spear, USE_TICKS - remainingTicks);
		}
	}

	/** It does not hit what its holder clicks at, as other weapons do. Whoever is thrown by a trident in their other hand still hits. */
	@Override
	public boolean onLeftClickEntity(final ItemStack spear, final EntityPlayer player, final Entity target) {
		return !SpinAttack.isActive(player);
	}

	@Override
	public boolean getIsRepairable(final ItemStack spear, final ItemStack material) {
		return OreDictionary.itemMatches(this.kind.material().getRepairItemStack(), material, false);
	}

	/** The same as a sword. */
	@Override
	public boolean takes(final Enchantment enchantment, final boolean isAtTable) {
		return enchantment == Enchantment.sharpness || enchantment == Enchantment.smite || enchantment == Enchantment.baneOfArthropods
				|| enchantment == Enchantment.knockback || enchantment == Enchantment.fireAspect || enchantment == Enchantment.looting;
	}
}
