package com.urntt.versionextra.item;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.brewing.LingeringRecipe;
import com.urntt.versionextra.shield.ShieldDecorationRecipe;
import com.urntt.versionextra.trim.TrimPattern;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.RecipeSorter;
import net.minecraftforge.oredict.ShapedOreRecipe;

/** The ways to craft the mod's items. */
public final class ExtraRecipes {
	/** What Forge calls planks of every kind of wood. */
	static final String PLANKS = "plankWood";

	private static final float SCRAP_EXPERIENCE = 2.0F;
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
		GameRegistry.addRecipe(new ShapedOreRecipe(ExtraBlocks.GRINDSTONE, "I-I", "# #", 'I', "stickWood", '-', new ItemStack(Blocks.stone_slab), '#',
				PLANKS));
		GameRegistry.addRecipe(new ShapedOreRecipe(ExtraBlocks.SMITHING_TABLE, "@@", "##", "##", '@', Items.iron_ingot, '#', PLANKS));
		addNetherite();
		BrewingRecipeRegistry.addRecipe(new LingeringRecipe());
		COPIED.forEach((pattern, block) -> addCopying(ExtraItems.trimTemplate(pattern), block));
	}

	private static void addNetherite() {
		GameRegistry.addSmelting(ExtraBlocks.ANCIENT_DEBRIS, new ItemStack(ExtraItems.NETHERITE_SCRAP), SCRAP_EXPERIENCE);
		GameRegistry.addShapelessRecipe(new ItemStack(ExtraItems.NETHERITE_INGOT), ExtraItems.NETHERITE_SCRAP, ExtraItems.NETHERITE_SCRAP,
				ExtraItems.NETHERITE_SCRAP, ExtraItems.NETHERITE_SCRAP, Items.gold_ingot, Items.gold_ingot, Items.gold_ingot, Items.gold_ingot);
		GameRegistry.addRecipe(new ItemStack(ExtraBlocks.NETHERITE_BLOCK), "###", "###", "###", '#', ExtraItems.NETHERITE_INGOT);
		GameRegistry.addShapelessRecipe(new ItemStack(ExtraItems.NETHERITE_INGOT, 9), ExtraBlocks.NETHERITE_BLOCK);
		addCopying(ExtraItems.NETHERITE_UPGRADE, Blocks.netherrack);
	}

	/** A template, diamonds, and the block that it is made of give two templates. */
	private static void addCopying(final Item template, final Block block) {
		GameRegistry.addRecipe(new ItemStack(template, 2), "#S#", "#C#", "###", '#', Items.diamond, 'S', template, 'C', block);
	}
}
