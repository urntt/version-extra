package com.urntt.versionextra.item;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.brewing.ItemDragonBreath;
import com.urntt.versionextra.netherite.ItemNetheriteArmor;
import com.urntt.versionextra.netherite.ItemNetheriteHorseArmor;
import com.urntt.versionextra.netherite.ItemNetheriteIngot;
import com.urntt.versionextra.netherite.ItemNetheriteTool;
import com.urntt.versionextra.netherite.Netherite;
import com.urntt.versionextra.smithing.ItemSmithingTemplate;
import com.urntt.versionextra.trim.TrimPattern;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemSword;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** The mod's items. */
public final class ExtraItems {
	private static final Map<String, Item> ALL = new LinkedHashMap<>();
	public static final ItemShield SHIELD = add("shield", new ItemShield());
	public static final ItemElytra ELYTRA = add("elytra", new ItemElytra());
	public static final ItemTotem TOTEM = add("totem_of_undying", new ItemTotem());
	public static final Item NETHERITE_SCRAP = add("netherite_scrap", new Item().setCreativeTab(CreativeTabs.tabMaterials));
	public static final Item NETHERITE_INGOT = add("netherite_ingot", new ItemNetheriteIngot());
	public static final Item AMETHYST_SHARD = add("amethyst_shard", new Item().setCreativeTab(CreativeTabs.tabMaterials));
	public static final Item COPPER_INGOT = add("copper_ingot", new Item().setCreativeTab(CreativeTabs.tabMaterials));
	public static final Item RESIN_BRICK = add("resin_brick", new Item().setCreativeTab(CreativeTabs.tabMaterials));
	public static final Item NETHERITE_SWORD = add("netherite_sword", new ItemSword(Netherite.TOOLS));
	public static final Item NETHERITE_SHOVEL = add("netherite_shovel", new ItemSpade(Netherite.TOOLS));
	public static final Item NETHERITE_PICKAXE = add("netherite_pickaxe", new ItemNetheriteTool.Pickaxe());
	public static final Item NETHERITE_AXE = add("netherite_axe", new ItemNetheriteTool.Axe());
	public static final Item NETHERITE_HOE = add("netherite_hoe", new ItemHoe(Netherite.TOOLS));
	public static final Item NETHERITE_HELMET = add("netherite_helmet", new ItemNetheriteArmor(0));
	public static final Item NETHERITE_CHESTPLATE = add("netherite_chestplate", new ItemNetheriteArmor(1));
	public static final Item NETHERITE_LEGGINGS = add("netherite_leggings", new ItemNetheriteArmor(2));
	public static final Item NETHERITE_BOOTS = add("netherite_boots", new ItemNetheriteArmor(3));
	public static final Item NETHERITE_HORSE_ARMOR = add("netherite_horse_armor", new ItemNetheriteHorseArmor());
	public static final Item NETHERITE_UPGRADE = add("netherite_upgrade_smithing_template", new ItemSmithingTemplate(null));
	private static final Map<TrimPattern, Item> TRIM_TEMPLATES = new EnumMap<>(TrimPattern.class);
	public static final Item DRAGON_BREATH;

	static {
		for (TrimPattern pattern : TrimPattern.values()) {
			TRIM_TEMPLATES.put(pattern, add(pattern.template(), new ItemSmithingTemplate(pattern)));
		}
		DRAGON_BREATH = add("dragon_breath", new ItemDragonBreath());
	}

	private ExtraItems() {
	}

	private static <T extends Item> T add(final String name, final T item) {
		item.setUnlocalizedName(VersionExtraMod.MOD_ID + "." + name);
		ALL.put(name, item);
		return item;
	}

	public static void register() {
		ALL.forEach((name, item) -> GameRegistry.registerItem(item, name));
	}

	/** The template that gives armor the {@code pattern}. */
	public static Item trimTemplate(final TrimPattern pattern) {
		return TRIM_TEMPLATES.get(pattern);
	}

	/** Every item by its name, without the mod's id. */
	public static Map<String, Item> all() {
		return Collections.unmodifiableMap(ALL);
	}
}
