package com.urntt.versionextra.item;

import com.urntt.versionextra.glide.Gliding;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** The elytra, worn on the chest instead of armor. {@link Gliding} lets its wearer glide. */
public final class ItemElytra extends Item {
	private static final int DURABILITY = 432;
	/** How {@link net.minecraft.item.ItemArmor#armorType} counts the chest. */
	private static final int CHEST_ARMOR = 1;
	/** Which slot of the inventory's screen holds what is worn on the chest. */
	private static final int CHEST_SLOT_ON_SCREEN = 6;

	ItemElytra() {
		this.setMaxStackSize(1);
		this.setMaxDamage(DURABILITY);
		this.setCreativeTab(CreativeTabs.tabTransport);
	}

	/** Whether {@code stack} is an elytra that still carries someone. It never breaks, but stops at its last use. */
	public static boolean isUsable(final ItemStack stack) {
		return stack != null && stack.getItem() instanceof ItemElytra
				&& !(stack.isItemStackDamageable() && stack.getItemDamage() >= stack.getMaxDamage() - 1);
	}

	@Override
	public EnumRarity getRarity(final ItemStack stack) {
		return EnumRarity.EPIC;
	}

	@Override
	public boolean isValidArmor(final ItemStack stack, final int armorType, final Entity entity) {
		return armorType == CHEST_ARMOR;
	}

	/** Swaps {@code stack} with what the player wears on the chest ({@code Equippable.swapWithEquipmentSlot}). */
	@Override
	public ItemStack onItemRightClick(final ItemStack stack, final World world, final EntityPlayer player) {
		ItemStack worn = Gliding.chest(player);
		// With urntt/version-forge, the Curse of Binding keeps what is worn in its slot.
		if (ItemStack.areItemStacksEqual(stack, worn) || !player.inventoryContainer.getSlot(CHEST_SLOT_ON_SCREEN).canTakeStack(player)) {
			return stack;
		}
		player.setCurrentItemOrArmor(Gliding.CHEST_SLOT, stack.copy());
		if (worn != null || !player.capabilities.isCreativeMode) {
			player.setCurrentItemOrArmor(0, worn);
		}
		// The inventory already holds what it should, and the game leaves it alone if the stack seems untouched.
		return stack;
	}
}
