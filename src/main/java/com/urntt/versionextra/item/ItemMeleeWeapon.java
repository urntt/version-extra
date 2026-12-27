package com.urntt.versionextra.item;

import com.google.common.collect.Multimap;
import com.urntt.versionextra.enchantment.ExtraEnchantment;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** What the mod's weapons have in common: they add to the damage of an empty hand, wear off, and break no blocks in creative mode. */
public abstract class ItemMeleeWeapon extends Item {
	private final double damage;
	private final int enchantability;

	protected ItemMeleeWeapon(final double damage, final int uses, final int enchantability) {
		this.damage = damage;
		this.enchantability = enchantability;
		this.setMaxStackSize(1);
		this.setMaxDamage(uses);
		this.setCreativeTab(CreativeTabs.tabCombat);
	}

	@Override
	public final Multimap<String, AttributeModifier> getAttributeModifiers(final ItemStack stack) {
		Multimap<String, AttributeModifier> modifiers = super.getAttributeModifiers(stack);
		modifiers.put(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName(),
				new AttributeModifier(itemModifierUUID, "Weapon modifier", this.damage, 0));
		return modifiers;
	}

	/** Called on the server for whoever took damage. */
	@Override
	public boolean hitEntity(final ItemStack stack, final EntityLivingBase target, final EntityLivingBase attacker) {
		stack.damageItem(1, attacker);
		return true;
	}

	@Override
	public final boolean onBlockDestroyed(final ItemStack stack, final World world, final Block block, final BlockPos pos,
			final EntityLivingBase holder) {
		if (block.getBlockHardness(world, pos) != 0.0F) {
			stack.damageItem(2, holder);
		}
		return true;
	}

	/** In creative mode, a hit at a block does not break it. */
	@Override
	public final boolean onBlockStartBreak(final ItemStack stack, final BlockPos pos, final EntityPlayer player) {
		return player.capabilities.isCreativeMode;
	}

	@Override
	public final int getItemEnchantability() {
		return this.enchantability;
	}

	/** The books follow in the creative inventory, too: a tab has them of the greatest levels, and the search has all. */
	@Override
	public void getSubItems(final Item item, final CreativeTabs tab, final List<ItemStack> stacks) {
		stacks.add(new ItemStack(item));
		ExtraEnchantment.addBooks(item, stacks, tab == null);
	}
}
