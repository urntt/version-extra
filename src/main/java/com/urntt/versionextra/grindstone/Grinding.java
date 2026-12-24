package com.urntt.versionextra.grindstone;

import java.util.Iterator;
import java.util.Map;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** What a grindstone does with one or two items ({@code GrindstoneMenu}). */
public final class Grinding {
	/** The curses, which only version-forge brings to 1.8.9, by the names that the newer game gives them. */
	private static final String[] CURSES = {"binding_curse", "vanishing_curse"};
	private static final String ENCHANTMENTS = "ench";
	private static final String STORED_ENCHANTMENTS = "StoredEnchantments";
	private static final String REPAIR_COST = "RepairCost";
	/** What two items gain when they become one, as a part of what a new one lasts. */
	private static final int BONUS_PERCENT = 5;
	private static final int PERCENT = 100;

	private Grinding() {
	}

	/** Whether {@code stack} is something for a grindstone. */
	static boolean accepts(final ItemStack stack) {
		return stack.isItemStackDamageable() || isEnchanted(stack);
	}

	private static boolean isEnchanted(final ItemStack stack) {
		return !EnchantmentHelper.getEnchantments(stack).isEmpty();
	}

	/** What comes out of the two slots, of which each may be empty, or {@code null}. */
	static ItemStack grind(final ItemStack first, final ItemStack second) {
		if (first != null && first.stackSize > 1 || second != null && second.stackSize > 1) {
			return null;
		}
		if (first != null && second != null) {
			return merge(first, second);
		}
		ItemStack only = first != null ? first : second;
		return only != null && isEnchanted(only) ? disenchant(only.copy(), EnchantmentHelper.getEnchantments(only)) : null;
	}

	private static ItemStack merge(final ItemStack first, final ItemStack second) {
		if (first.getItem() != second.getItem()) {
			return null;
		}
		ItemStack merged = first.copy();
		if (first.isItemStackDamageable()) {
			int whole = first.getMaxDamage();
			int left = whole - first.getItemDamage() + whole - second.getItemDamage() + whole * BONUS_PERCENT / PERCENT;
			merged.setItemDamage(Math.max(whole - left, 0));
		} else if (first.getMaxStackSize() > 1 && ItemStack.areItemStacksEqual(first, second)) {
			merged.stackSize = 2;
		} else {
			return null;
		}
		Map<Integer, Integer> enchantments = EnchantmentHelper.getEnchantments(first);
		EnchantmentHelper.getEnchantments(second).forEach((id, level) -> {
			if (!isCurse(id) || !enchantments.containsKey(id)) {
				enchantments.merge(id, level, Math::max);
			}
		});
		return disenchant(merged, enchantments);
	}

	/** Leaves only the curses among {@code enchantments} on {@code stack}. */
	private static ItemStack disenchant(final ItemStack stack, final Map<Integer, Integer> enchantments) {
		ItemStack left = stack;
		int repairCost = 0;
		for (Iterator<Integer> ids = enchantments.keySet().iterator(); ids.hasNext();) {
			if (isCurse(ids.next())) {
				// As much as an anvil adds for each time that it worked on an item.
				repairCost = 2 * repairCost + 1;
			} else {
				ids.remove();
			}
		}
		if (left.getItem() == Items.enchanted_book && enchantments.isEmpty()) {
			left = new ItemStack(Items.book, stack.stackSize);
			left.setTagCompound(stack.getTagCompound());
		}
		NBTTagCompound data = left.getTagCompound();
		if (data != null) {
			data.removeTag(ENCHANTMENTS);
			data.removeTag(STORED_ENCHANTMENTS);
			data.removeTag(REPAIR_COST);
			if (data.hasNoTags()) {
				left.setTagCompound(null);
			}
		}
		if (!enchantments.isEmpty()) {
			EnchantmentHelper.setEnchantments(enchantments, left);
			left.setRepairCost(repairCost);
		}
		return left;
	}

	/** The least levels that the enchantments of {@code stack}, or {@code null}, need, together. */
	static int worth(final ItemStack stack) {
		int worth = 0;
		if (stack != null) {
			for (Map.Entry<Integer, Integer> entry : EnchantmentHelper.getEnchantments(stack).entrySet()) {
				Enchantment enchantment = Enchantment.getEnchantmentById(entry.getKey());
				if (enchantment != null && !isCurse(entry.getKey())) {
					worth += enchantment.getMinEnchantability(entry.getValue());
				}
			}
		}
		return worth;
	}

	private static boolean isCurse(final int id) {
		for (String name : CURSES) {
			Enchantment curse = Enchantment.getEnchantmentByLocation(name);
			if (curse != null && curse.effectId == id) {
				return true;
			}
		}
		return false;
	}
}
