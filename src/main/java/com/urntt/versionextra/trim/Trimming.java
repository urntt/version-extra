package com.urntt.versionextra.trim;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.urntt.versionextra.copper.Copper;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.netherite.Netherite;
import com.urntt.versionextra.turtle.ItemTurtleHelmet;
import java.util.Collections;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemArmor.ArmorMaterial;
import net.minecraft.item.ItemStack;

/** Which armor can have a trim, and what the trims are made of. */
public final class Trimming {
	/** The armor whose shape the patterns are made for. That of other mods may have another one. */
	private static final Set<ArmorMaterial> ARMOR = Collections.newSetFromMap(new IdentityHashMap<>());

	private static final Map<ArmorMaterial, TrimMaterial> SAME = new IdentityHashMap<>();
	private static final BiMap<Item, TrimMaterial> MATERIALS = HashBiMap.create();

	static {
		ARMOR.addAll(EnumSet.of(ArmorMaterial.LEATHER, ArmorMaterial.CHAIN, ArmorMaterial.IRON, ArmorMaterial.GOLD, ArmorMaterial.DIAMOND));
		ARMOR.add(Netherite.ARMOR);
		ARMOR.add(Copper.ARMOR);
		ARMOR.add(ItemTurtleHelmet.MATERIAL);
		SAME.put(ArmorMaterial.IRON, TrimMaterial.IRON);
		SAME.put(ArmorMaterial.GOLD, TrimMaterial.GOLD);
		SAME.put(ArmorMaterial.DIAMOND, TrimMaterial.DIAMOND);
		SAME.put(Netherite.ARMOR, TrimMaterial.NETHERITE);
		SAME.put(Copper.ARMOR, TrimMaterial.COPPER);
		MATERIALS.put(Items.quartz, TrimMaterial.QUARTZ);
		MATERIALS.put(Items.iron_ingot, TrimMaterial.IRON);
		MATERIALS.put(ExtraItems.NETHERITE_INGOT, TrimMaterial.NETHERITE);
		MATERIALS.put(Items.redstone, TrimMaterial.REDSTONE);
		MATERIALS.put(ExtraItems.COPPER_INGOT, TrimMaterial.COPPER);
		MATERIALS.put(Items.gold_ingot, TrimMaterial.GOLD);
		MATERIALS.put(Items.emerald, TrimMaterial.EMERALD);
		MATERIALS.put(Items.diamond, TrimMaterial.DIAMOND);
		MATERIALS.put(ExtraItems.AMETHYST_SHARD, TrimMaterial.AMETHYST);
		MATERIALS.put(ExtraItems.RESIN_BRICK, TrimMaterial.RESIN);
	}

	private Trimming() {
	}

	public static boolean isTrimmable(final ItemStack stack) {
		return stack.getItem() instanceof ItemArmor && ARMOR.contains(((ItemArmor) stack.getItem()).getArmorMaterial());
	}

	/** What {@code stack} makes a trim of, or {@code null}. */
	public static TrimMaterial material(final ItemStack stack) {
		Item item = stack.getItem();
		if (item == Items.dye) {
			return stack.getMetadata() == EnumDyeColor.BLUE.getDyeDamage() ? TrimMaterial.LAPIS : null;
		}
		return MATERIALS.get(item);
	}

	/** The item that makes a trim of {@code material}. */
	public static ItemStack item(final TrimMaterial material) {
		if (material == TrimMaterial.LAPIS) {
			return new ItemStack(Items.dye, 1, EnumDyeColor.BLUE.getDyeDamage());
		}
		return new ItemStack(MATERIALS.inverse().get(material));
	}

	/**
	 * The name of the colors that a trim of {@code material} has on {@code armor}: darker ones if both are made of the
	 * same, as one could not see it otherwise.
	 */
	public static String palette(final TrimMaterial material, final ArmorMaterial armor) {
		return material.id() + (SAME.get(armor) == material ? "_darker" : "");
	}
}
