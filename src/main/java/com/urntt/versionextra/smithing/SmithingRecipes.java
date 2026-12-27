package com.urntt.versionextra.smithing;

import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.spear.SpearKind;
import com.urntt.versionextra.trim.ArmorTrim;
import com.urntt.versionextra.trim.TrimMaterial;
import com.urntt.versionextra.trim.TrimPattern;
import com.urntt.versionextra.trim.Trimming;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** What a smithing table makes: netherite equipment out of that of diamond, and armor with trims. */
public final class SmithingRecipes {
	private static final Map<Item, Item> UPGRADES = new HashMap<>();

	private SmithingRecipes() {
	}

	/** Called when all items exist. */
	public static void register() {
		UPGRADES.put(Items.diamond_sword, ExtraItems.NETHERITE_SWORD);
		UPGRADES.put(Items.diamond_shovel, ExtraItems.NETHERITE_SHOVEL);
		UPGRADES.put(Items.diamond_pickaxe, ExtraItems.NETHERITE_PICKAXE);
		UPGRADES.put(Items.diamond_axe, ExtraItems.NETHERITE_AXE);
		UPGRADES.put(Items.diamond_hoe, ExtraItems.NETHERITE_HOE);
		UPGRADES.put(ExtraItems.spear(SpearKind.DIAMOND), ExtraItems.spear(SpearKind.NETHERITE));
		UPGRADES.put(Items.diamond_helmet, ExtraItems.NETHERITE_HELMET);
		UPGRADES.put(Items.diamond_chestplate, ExtraItems.NETHERITE_CHESTPLATE);
		UPGRADES.put(Items.diamond_leggings, ExtraItems.NETHERITE_LEGGINGS);
		UPGRADES.put(Items.diamond_boots, ExtraItems.NETHERITE_BOOTS);
		UPGRADES.put(Items.diamond_horse_armor, ExtraItems.NETHERITE_HORSE_ARMOR);
	}

	static boolean isTemplate(final ItemStack stack) {
		return stack.getItem() instanceof ItemSmithingTemplate;
	}

	static boolean isBase(final ItemStack stack) {
		return UPGRADES.containsKey(stack.getItem()) || Trimming.isTrimmable(stack);
	}

	static boolean isAddition(final ItemStack stack) {
		return stack.getItem() == ExtraItems.NETHERITE_INGOT || Trimming.material(stack) != null;
	}

	/** What becomes of {@code base}, or {@code null} if it does not fit to the others, of which each may be missing. */
	static ItemStack result(final ItemStack template, final ItemStack base, final ItemStack addition) {
		if (template == null || base == null || addition == null || !isTemplate(template)) {
			return null;
		}
		TrimPattern pattern = ((ItemSmithingTemplate) template.getItem()).pattern();
		return pattern == null ? upgrade(base, addition) : trim(pattern, base, addition);
	}

	/** Everything about the item stays: how worn it is, its enchantments, its name, and its trim. */
	private static ItemStack upgrade(final ItemStack base, final ItemStack addition) {
		Item upgraded = UPGRADES.get(base.getItem());
		if (upgraded == null || addition.getItem() != ExtraItems.NETHERITE_INGOT) {
			return null;
		}
		ItemStack result = new ItemStack(upgraded, 1, base.getItemDamage());
		if (base.hasTagCompound()) {
			result.setTagCompound((NBTTagCompound) base.getTagCompound().copy());
		}
		return result;
	}

	private static ItemStack trim(final TrimPattern pattern, final ItemStack base, final ItemStack addition) {
		TrimMaterial material = Trimming.material(addition);
		if (material == null || !Trimming.isTrimmable(base)) {
			return null;
		}
		ArmorTrim trim = new ArmorTrim(material, pattern);
		if (trim.equals(ArmorTrim.of(base))) {
			return null;
		}
		ItemStack result = base.copy();
		result.stackSize = 1;
		trim.putOn(result);
		return result;
	}
}
