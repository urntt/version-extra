package com.urntt.versionextra.item;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.Dyes;
import com.urntt.versionextra.brewing.ItemDragonBreath;
import com.urntt.versionextra.bundle.ItemBundle;
import com.urntt.versionextra.copper.Copper;
import com.urntt.versionextra.crossbow.ItemCrossbow;
import com.urntt.versionextra.horse.HorseArmor;
import com.urntt.versionextra.horse.ItemHorseArmor;
import com.urntt.versionextra.mace.ItemMace;
import com.urntt.versionextra.netherite.ItemNetheriteIngot;
import com.urntt.versionextra.netherite.Netherite;
import com.urntt.versionextra.record.ItemDiscFragment;
import com.urntt.versionextra.record.ItemMusicDisc;
import com.urntt.versionextra.record.MusicDisc;
import com.urntt.versionextra.smithing.ItemSmithingTemplate;
import com.urntt.versionextra.spear.ItemSpear;
import com.urntt.versionextra.spear.SpearKind;
import com.urntt.versionextra.spyglass.ItemSpyglass;
import com.urntt.versionextra.trident.ItemTrident;
import com.urntt.versionextra.trim.TrimPattern;
import com.urntt.versionextra.turtle.ItemTurtleHelmet;
import com.urntt.versionextra.wind.ItemWindCharge;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.EnumDyeColor;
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
	public static final Item NETHERITE_SCRAP = add("netherite_scrap", material());
	public static final Item NETHERITE_INGOT = add("netherite_ingot", new ItemNetheriteIngot());
	public static final Item AMETHYST_SHARD = add("amethyst_shard", material());
	public static final Item COPPER_INGOT = add("copper_ingot", material());
	public static final Item RESIN_BRICK = add("resin_brick", material());
	public static final Item NETHERITE_SWORD = add("netherite_sword", new ItemSword(Netherite.TOOLS));
	public static final Item NETHERITE_SHOVEL = add("netherite_shovel", new ItemSpade(Netherite.TOOLS));
	public static final Item NETHERITE_PICKAXE = add("netherite_pickaxe", new ItemExtraTool.Pickaxe(Netherite.TOOLS));
	public static final Item NETHERITE_AXE = add("netherite_axe", new ItemExtraTool.Axe(Netherite.TOOLS));
	public static final Item NETHERITE_HOE = add("netherite_hoe", new ItemHoe(Netherite.TOOLS));
	public static final Item NETHERITE_HELMET = add("netherite_helmet", new ItemExtraArmor(Netherite.ARMOR, "netherite", 0));
	public static final Item NETHERITE_CHESTPLATE = add("netherite_chestplate", new ItemExtraArmor(Netherite.ARMOR, "netherite", 1));
	public static final Item NETHERITE_LEGGINGS = add("netherite_leggings", new ItemExtraArmor(Netherite.ARMOR, "netherite", 2));
	public static final Item NETHERITE_BOOTS = add("netherite_boots", new ItemExtraArmor(Netherite.ARMOR, "netherite", 3));
	public static final Item NETHERITE_HORSE_ARMOR = add("netherite_horse_armor", new ItemHorseArmor(HorseArmor.NETHERITE));
	public static final Item NETHERITE_UPGRADE = add("netherite_upgrade_smithing_template", new ItemSmithingTemplate(null));
	private static final Map<TrimPattern, Item> TRIM_TEMPLATES = new EnumMap<>(TrimPattern.class);
	public static final Item DRAGON_BREATH;
	public static final Item COPPER_NUGGET;
	public static final Item COPPER_SWORD;
	public static final Item COPPER_SHOVEL;
	public static final Item COPPER_PICKAXE;
	public static final Item COPPER_AXE;
	public static final Item COPPER_HOE;
	public static final Item COPPER_HELMET;
	public static final Item COPPER_CHESTPLATE;
	public static final Item COPPER_LEGGINGS;
	public static final Item COPPER_BOOTS;
	public static final Item COPPER_HORSE_ARMOR;
	public static final Item RAW_IRON;
	public static final Item RAW_COPPER;
	public static final Item RAW_GOLD;
	public static final Item SHULKER_SHELL;
	public static final Item SPYGLASS;
	public static final Item TURTLE_SCUTE;
	public static final Item TURTLE_HELMET;
	public static final Item SPECTRAL_ARROW;
	public static final Item DISC_FRAGMENT;
	public static final Item BREEZE_ROD;
	public static final Item WIND_CHARGE;
	public static final Item MACE;
	public static final Item CROSSBOW;
	public static final Item TRIDENT;
	private static final Map<SpearKind, Item> SPEARS = new EnumMap<>(SpearKind.class);
	private static final Map<MusicDisc, Item> MUSIC_DISCS = new EnumMap<>(MusicDisc.class);
	/** The one without a color. */
	private static final Item BUNDLE;
	private static final Map<EnumDyeColor, Item> BUNDLES = new EnumMap<>(EnumDyeColor.class);

	static {
		for (TrimPattern pattern : TrimPattern.values()) {
			TRIM_TEMPLATES.put(pattern, add(pattern.template(), new ItemSmithingTemplate(pattern)));
		}
		DRAGON_BREATH = add("dragon_breath", new ItemDragonBreath());
		COPPER_NUGGET = add("copper_nugget", material());
		COPPER_SWORD = add("copper_sword", new ItemSword(Copper.TOOLS));
		COPPER_SHOVEL = add("copper_shovel", new ItemSpade(Copper.TOOLS));
		COPPER_PICKAXE = add("copper_pickaxe", new ItemExtraTool.Pickaxe(Copper.TOOLS));
		COPPER_AXE = add("copper_axe", new ItemExtraTool.Axe(Copper.TOOLS));
		COPPER_HOE = add("copper_hoe", new ItemHoe(Copper.TOOLS));
		COPPER_HELMET = add("copper_helmet", new ItemExtraArmor(Copper.ARMOR, "copper", 0));
		COPPER_CHESTPLATE = add("copper_chestplate", new ItemExtraArmor(Copper.ARMOR, "copper", 1));
		COPPER_LEGGINGS = add("copper_leggings", new ItemExtraArmor(Copper.ARMOR, "copper", 2));
		COPPER_BOOTS = add("copper_boots", new ItemExtraArmor(Copper.ARMOR, "copper", 3));
		COPPER_HORSE_ARMOR = add("copper_horse_armor", new ItemHorseArmor(HorseArmor.COPPER));
		RAW_IRON = add("raw_iron", material());
		RAW_COPPER = add("raw_copper", material());
		RAW_GOLD = add("raw_gold", material());
		SHULKER_SHELL = add("shulker_shell", material());
		BUNDLE = add("bundle", new ItemBundle());
		for (EnumDyeColor color : EnumDyeColor.values()) {
			BUNDLES.put(color, add(Dyes.newerName(color) + "_bundle", new ItemBundle()));
		}
		SPYGLASS = add("spyglass", new ItemSpyglass());
		TURTLE_SCUTE = add("turtle_scute", material());
		TURTLE_HELMET = add("turtle_helmet", new ItemTurtleHelmet());
		SPECTRAL_ARROW = add("spectral_arrow", new Item().setCreativeTab(CreativeTabs.tabCombat));
		for (MusicDisc disc : MusicDisc.values()) {
			MUSIC_DISCS.put(disc, add(disc.item(), new ItemMusicDisc(disc)));
		}
		DISC_FRAGMENT = add("disc_fragment_5", new ItemDiscFragment());
		BREEZE_ROD = add("breeze_rod", material().setFull3D());
		WIND_CHARGE = add("wind_charge", new ItemWindCharge());
		MACE = add("mace", new ItemMace());
		CROSSBOW = add("crossbow", new ItemCrossbow());
		TRIDENT = add("trident", new ItemTrident());
		for (SpearKind kind : SpearKind.values()) {
			SPEARS.put(kind, add(kind.item(), new ItemSpear(kind)));
		}
	}

	private ExtraItems() {
	}

	/** An item that is only there to make others of. */
	private static Item material() {
		return new Item().setCreativeTab(CreativeTabs.tabMaterials);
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

	/** The bundle of {@code color}, or the one without a color for {@code null}. */
	public static Item bundle(final EnumDyeColor color) {
		return color == null ? BUNDLE : BUNDLES.get(color);
	}

	public static Item spear(final SpearKind kind) {
		return SPEARS.get(kind);
	}

	public static Item musicDisc(final MusicDisc disc) {
		return MUSIC_DISCS.get(disc);
	}

	/** Every item by its name, without the mod's id. */
	public static Map<String, Item> all() {
		return Collections.unmodifiableMap(ALL);
	}
}
