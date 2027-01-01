package com.urntt.versionextra.item;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.brewing.LingeringRecipe;
import com.urntt.versionextra.potion.ExtraPotionRecipe;
import com.urntt.versionextra.record.MusicDisc;
import com.urntt.versionextra.shield.ShieldDecorationRecipe;
import com.urntt.versionextra.spear.SpearKind;
import com.urntt.versionextra.trim.TrimPattern;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.RecipeSorter;
import net.minecraftforge.oredict.ShapedOreRecipe;

/** The ways to craft the mod's items. */
public final class ExtraRecipes {
	/** What Forge calls planks of every kind of wood. */
	static final String PLANKS = "plankWood";
	private static final String STICK = "stickWood";
	private static final String[] SPEAR = {"  X", " # ", "#  "};
	private static final int TOOL_FUEL = 200;
	private static final int CROSSBOW_FUEL = 300;
	private static final String LOGS = "logWood";

	private static final float SCRAP_EXPERIENCE = 2.0F;
	private static final float INGOT_EXPERIENCE = 0.7F;
	private static final float GOLD_EXPERIENCE = 1.0F;
	private static final float NUGGET_EXPERIENCE = 0.1F;
	private static final float GLAZE_EXPERIENCE = 0.1F;
	/** The block that copies each template. 1.8.9 has none of those of the others: bolt, flow, silence, snout, spire, and ward. */
	private static final Map<TrimPattern, Block> COPIED = new EnumMap<>(TrimPattern.class);

	static {
		COPIED.put(TrimPattern.COAST, Blocks.cobblestone);
		COPIED.put(TrimPattern.DUNE, Blocks.sandstone);
		COPIED.put(TrimPattern.EYE, Blocks.end_stone);
		COPIED.put(TrimPattern.HOST, Blocks.hardened_clay);
		COPIED.put(TrimPattern.RAISER, Blocks.hardened_clay);
		COPIED.put(TrimPattern.RIB, Blocks.netherrack);
		COPIED.put(TrimPattern.SENTRY, Blocks.cobblestone);
		COPIED.put(TrimPattern.SHAPER, Blocks.hardened_clay);
		COPIED.put(TrimPattern.TIDE, Blocks.prismarine);
		COPIED.put(TrimPattern.VEX, Blocks.cobblestone);
		COPIED.put(TrimPattern.WAYFINDER, Blocks.hardened_clay);
		COPIED.put(TrimPattern.WILD, Blocks.mossy_cobblestone);
	}

	private ExtraRecipes() {
	}

	public static void register() {
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ExtraItems.SHIELD), "WoW", "WWW", " W ", 'W', PLANKS, 'o', Items.iron_ingot));
		RecipeSorter.register(VersionExtraMod.MOD_ID + ":shield_decoration", ShieldDecorationRecipe.class, RecipeSorter.Category.SHAPELESS,
				"after:minecraft:shapeless");
		GameRegistry.addRecipe(new ShieldDecorationRecipe());
		RecipeSorter.register(VersionExtraMod.MOD_ID + ":dyeing", DyeingRecipe.class, RecipeSorter.Category.SHAPELESS, "after:minecraft:shapeless");
		GameRegistry.addRecipe(new DyeingRecipe());
		GameRegistry.addRecipe(new ShapedOreRecipe(ExtraBlocks.GRINDSTONE, "I-I", "# #", 'I', STICK, '-', new ItemStack(Blocks.stone_slab), '#',
				PLANKS));
		GameRegistry.addRecipe(new ShapedOreRecipe(ExtraBlocks.SMITHING_TABLE, "@@", "##", "##", '@', Items.iron_ingot, '#', PLANKS));
		addNetherite();
		addCopper();
		addRawOres();
		addColored();
		addAmethyst();
		addWorkshop();
		GameRegistry.addRecipe(new ShapedOreRecipe(ExtraBlocks.BARREL, "PSP", "P P", "PSP", 'P', PLANKS, 'S', "slabWood"));
		GameRegistry.addRecipe(new ItemStack(ExtraBlocks.shulkerBox(null)), "-", "#", "-", '-', ExtraItems.SHULKER_SHELL, '#', Blocks.chest);
		GameRegistry.addRecipe(new ItemStack(ExtraItems.bundle(null)), "-", "#", '-', Items.string, '#', Items.leather);
		GameRegistry.addRecipe(new ItemStack(ExtraItems.CROSSBOW), "#&#", "~$~", " # ", '#', Items.stick, '&', Items.iron_ingot, '~', Items.string,
				'$', Blocks.tripwire_hook);
		GameRegistry.addRecipe(new ItemStack(ExtraItems.SPYGLASS), "#", "X", "X", '#', ExtraItems.AMETHYST_SHARD, 'X', ExtraItems.COPPER_INGOT);
		GameRegistry.addRecipe(new ItemStack(ExtraItems.TURTLE_HELMET), "XXX", "X X", 'X', ExtraItems.TURTLE_SCUTE);
		GameRegistry.addRecipe(new ItemStack(ExtraItems.SPECTRAL_ARROW, 2), " # ", "#X#", " # ", '#', Items.glowstone_dust, 'X', Items.arrow);
		addSpears();
		addDiscs();
		GameRegistry.addShapelessRecipe(new ItemStack(ExtraItems.WIND_CHARGE, 4), ExtraItems.BREEZE_ROD);
		GameRegistry.addRecipe(new ItemStack(ExtraItems.MACE), "#", "I", '#', ExtraBlocks.HEAVY_CORE, 'I', ExtraItems.BREEZE_ROD);
		BrewingRecipeRegistry.addRecipe(new LingeringRecipe());
		BrewingRecipeRegistry.addRecipe(new ExtraPotionRecipe());
		COPIED.forEach((pattern, block) -> addCopying(ExtraItems.trimTemplate(pattern), block));
	}

	/** Other mods find the discs under the same name as 1.8.9's. */
	private static void addDiscs() {
		for (MusicDisc disc : MusicDisc.values()) {
			OreDictionary.registerOre("record", ExtraItems.musicDisc(disc));
		}
		Item part = ExtraItems.DISC_FRAGMENT;
		GameRegistry.addRecipe(new ItemStack(ExtraItems.musicDisc(MusicDisc.FIVE)), "###", "###", "###", '#', part);
	}

	private static void addNetherite() {
		GameRegistry.addSmelting(ExtraBlocks.ANCIENT_DEBRIS, new ItemStack(ExtraItems.NETHERITE_SCRAP), SCRAP_EXPERIENCE);
		GameRegistry.addShapelessRecipe(new ItemStack(ExtraItems.NETHERITE_INGOT), ExtraItems.NETHERITE_SCRAP, ExtraItems.NETHERITE_SCRAP,
				ExtraItems.NETHERITE_SCRAP, ExtraItems.NETHERITE_SCRAP, Items.gold_ingot, Items.gold_ingot, Items.gold_ingot, Items.gold_ingot);
		GameRegistry.addRecipe(new ItemStack(ExtraBlocks.NETHERITE_BLOCK), "###", "###", "###", '#', ExtraItems.NETHERITE_INGOT);
		GameRegistry.addShapelessRecipe(new ItemStack(ExtraItems.NETHERITE_INGOT, 9), ExtraBlocks.NETHERITE_BLOCK);
		addCopying(ExtraItems.NETHERITE_UPGRADE, Blocks.netherrack);
	}

	private static void addCopper() {
		Item ingot = ExtraItems.COPPER_INGOT;
		GameRegistry.addShapelessRecipe(new ItemStack(ExtraItems.COPPER_NUGGET, 9), ingot);
		GameRegistry.addRecipe(new ItemStack(ingot), "###", "###", "###", '#', ExtraItems.COPPER_NUGGET);
		addTool(ExtraItems.COPPER_SWORD, ingot, "X", "X", "#");
		addTool(ExtraItems.COPPER_SHOVEL, ingot, "X", "#", "#");
		addTool(ExtraItems.COPPER_PICKAXE, ingot, "XXX", " # ", " # ");
		addTool(ExtraItems.COPPER_AXE, ingot, "XX", "X#", " #");
		addTool(ExtraItems.COPPER_HOE, ingot, "XX", " #", " #");
		GameRegistry.addRecipe(new ItemStack(ExtraItems.COPPER_HELMET), "XXX", "X X", 'X', ingot);
		GameRegistry.addRecipe(new ItemStack(ExtraItems.COPPER_CHESTPLATE), "X X", "XXX", "XXX", 'X', ingot);
		GameRegistry.addRecipe(new ItemStack(ExtraItems.COPPER_LEGGINGS), "XXX", "X X", "X X", 'X', ingot);
		GameRegistry.addRecipe(new ItemStack(ExtraItems.COPPER_BOOTS), "X X", "X X", 'X', ingot);
		for (Item item : new Item[] {ExtraItems.COPPER_SWORD, ExtraItems.COPPER_SHOVEL, ExtraItems.COPPER_PICKAXE, ExtraItems.COPPER_AXE,
				ExtraItems.COPPER_HOE, ExtraItems.COPPER_HELMET, ExtraItems.COPPER_CHESTPLATE, ExtraItems.COPPER_LEGGINGS, ExtraItems.COPPER_BOOTS,
				ExtraItems.COPPER_HORSE_ARMOR, ExtraItems.spear(SpearKind.COPPER)}) {
			GameRegistry.addSmelting(item, new ItemStack(ExtraItems.COPPER_NUGGET), NUGGET_EXPERIENCE);
		}
	}

	/** That of netherite is made at a smithing table. */
	private static void addSpears() {
		addTool(ExtraItems.spear(SpearKind.WOODEN), PLANKS, SPEAR);
		addTool(ExtraItems.spear(SpearKind.STONE), "cobblestone", SPEAR);
		addTool(ExtraItems.spear(SpearKind.COPPER), ExtraItems.COPPER_INGOT, SPEAR);
		addTool(ExtraItems.spear(SpearKind.IRON), "ingotIron", SPEAR);
		addTool(ExtraItems.spear(SpearKind.GOLDEN), "ingotGold", SPEAR);
		addTool(ExtraItems.spear(SpearKind.DIAMOND), "gemDiamond", SPEAR);
		GameRegistry.registerFuelHandler(ExtraRecipes::burnTime);
	}

	/** How long items burn that 1.8.9 does not know, in ticks. Other mods' items are not this one's business. */
	private static int burnTime(final ItemStack fuel) {
		return fuel.getItem() == ExtraItems.spear(SpearKind.WOODEN) ? TOOL_FUEL : fuel.getItem() == ExtraItems.CROSSBOW ? CROSSBOW_FUEL : 0;
	}

	private static void addTool(final Item tool, final Object material, final String... rows) {
		GameRegistry.addRecipe(new ShapedOreRecipe(tool, rows, 'X', material, '#', STICK));
	}

	private static void addRawOres() {
		addRawOre(ExtraItems.RAW_IRON, ExtraBlocks.RAW_IRON_BLOCK, Items.iron_ingot, INGOT_EXPERIENCE);
		addRawOre(ExtraItems.RAW_COPPER, ExtraBlocks.RAW_COPPER_BLOCK, ExtraItems.COPPER_INGOT, INGOT_EXPERIENCE);
		addRawOre(ExtraItems.RAW_GOLD, ExtraBlocks.RAW_GOLD_BLOCK, Items.gold_ingot, GOLD_EXPERIENCE);
	}

	private static void addRawOre(final Item raw, final Block block, final Item ingot, final float experience) {
		GameRegistry.addSmelting(raw, new ItemStack(ingot), experience);
		GameRegistry.addRecipe(new ItemStack(block), "###", "###", "###", '#', raw);
		GameRegistry.addShapelessRecipe(new ItemStack(raw, 9), block);
	}

	private static void addColored() {
		for (EnumDyeColor color : EnumDyeColor.values()) {
			ItemStack sand = new ItemStack(Blocks.sand);
			GameRegistry.addShapelessRecipe(new ItemStack(ExtraBlocks.CONCRETE_POWDER, 8, color.getMetadata()),
					new ItemStack(Items.dye, 1, color.getDyeDamage()), sand, sand, sand, sand, Blocks.gravel, Blocks.gravel, Blocks.gravel, Blocks.gravel);
			GameRegistry.addSmelting(new ItemStack(Blocks.stained_hardened_clay, 1, color.getMetadata()),
					new ItemStack(ExtraBlocks.glazedTerracotta(color)), GLAZE_EXPERIENCE);
		}
	}

	private static void addAmethyst() {
		GameRegistry.addRecipe(new ItemStack(ExtraBlocks.AMETHYST_BLOCK), "##", "##", '#', ExtraItems.AMETHYST_SHARD);
		GameRegistry.addRecipe(new ItemStack(ExtraBlocks.TINTED_GLASS, 2), " S ", "SGS", " S ", 'S', ExtraItems.AMETHYST_SHARD, 'G', Blocks.glass);
	}

	private static void addWorkshop() {
		// The newer game wants smooth stone for a blast furnace, which 1.8.9 only has as double slabs that nobody can get.
		ItemStack stone = new ItemStack(Blocks.stone);
		GameRegistry.addRecipe(new ItemStack(ExtraBlocks.BLAST_FURNACE), "III", "IXI", "###", 'I', Items.iron_ingot, 'X', Blocks.furnace, '#', stone);
		GameRegistry.addRecipe(new ShapedOreRecipe(ExtraBlocks.SMOKER, " # ", "#X#", " # ", '#', LOGS, 'X', Blocks.furnace));
		GameRegistry.addRecipe(new ItemStack(ExtraBlocks.MAGMA_BLOCK), "##", "##", '#', Items.magma_cream);
		GameRegistry.addRecipe(new ItemStack(ExtraBlocks.OBSERVER), "###", "RRQ", "###", '#', Blocks.cobblestone, 'R', Items.redstone,
				'Q', Items.quartz);
		GameRegistry.addRecipe(new ShapedOreRecipe(ExtraBlocks.CAMPFIRE, " S ", "SCS", "LLL", 'S', STICK,
				'C', new ItemStack(Items.coal, 1, OreDictionary.WILDCARD_VALUE), 'L', LOGS));
		GameRegistry.addRecipe(new ItemStack(ExtraBlocks.STONECUTTER), " I ", "###", 'I', Items.iron_ingot, '#', stone);
	}

	/** A template, diamonds, and the block that it is made of give two templates. */
	private static void addCopying(final Item template, final Block block) {
		GameRegistry.addRecipe(new ItemStack(template, 2), "#S#", "#C#", "###", '#', Items.diamond, 'S', template, 'C', block);
	}
}
