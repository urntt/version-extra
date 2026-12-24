package com.urntt.versionextra.item;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.shield.ShieldDecorationRecipe;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.RecipeSorter;
import net.minecraftforge.oredict.ShapedOreRecipe;

/** The ways to craft the mod's items. */
public final class ExtraRecipes {
	/** What Forge calls planks of every kind of wood. */
	static final String PLANKS = "plankWood";

	private ExtraRecipes() {
	}

	public static void register() {
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ExtraItems.SHIELD), "WoW", "WWW", " W ", 'W', PLANKS, 'o', Items.iron_ingot));
		RecipeSorter.register(VersionExtraMod.MOD_ID + ":shield_decoration", ShieldDecorationRecipe.class, RecipeSorter.Category.SHAPELESS,
				"after:minecraft:shapeless");
		GameRegistry.addRecipe(new ShieldDecorationRecipe());
	}
}
