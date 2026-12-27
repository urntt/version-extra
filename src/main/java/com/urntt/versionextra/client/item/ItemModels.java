package com.urntt.versionextra.client.item;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.Dyes;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.bundle.ItemBundle;
import com.urntt.versionextra.client.bundle.BundleIcon;
import com.urntt.versionextra.client.crossbow.CrossbowModels;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.item.ItemElytra;
import java.util.Arrays;
import net.minecraft.client.renderer.ItemMeshDefinition;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraftforge.client.model.ModelLoader;

/** Tells the game which model file each of the mod's items has: mostly the one with the item's name, whatever its state. */
public final class ItemModels {
	private static final String VARIANT = "inventory";

	private ItemModels() {
	}

	public static void register() {
		ExtraItems.all().forEach((name, item) -> {
			if (item instanceof ItemBundle) {
				register(item, stack -> of(name + BundleIcon.part().suffix()),
						Arrays.stream(BundleIcon.Part.values()).map(part -> of(name + part.suffix())).toArray(ModelResourceLocation[]::new));
			} else if (item == ExtraItems.CROSSBOW) {
				register(item, CrossbowModels::of, CrossbowModels.all());
			} else if (item != ExtraItems.ELYTRA) {
				register(item, stack -> of(name), HeldShapes.models(name));
			}
		});
		ExtraBlocks.all().forEach((name, block) -> {
			if (ExtraBlocks.isColored(block)) {
				register(Item.getItemFromBlock(block), stack -> of(name, EnumDyeColor.byMetadata(stack.getMetadata())),
						Arrays.stream(EnumDyeColor.values()).map(color -> of(name, color)).toArray(ModelResourceLocation[]::new));
			} else {
				register(Item.getItemFromBlock(block), stack -> of(name), of(name));
			}
		});
		ModelResourceLocation whole = of("elytra");
		ModelResourceLocation broken = of("elytra_broken");
		register(ExtraItems.ELYTRA, stack -> ItemElytra.isUsable(stack) ? whole : broken, whole, broken);
	}

	private static void register(final Item item, final ItemMeshDefinition model, final ModelResourceLocation... all) {
		ModelBakery.registerItemVariants(item, all);
		ModelLoader.setCustomMeshDefinition(item, model);
	}

	/** Where the model of the item {@code name} in one of its colors is, by the name 26.4.1 gives that item. */
	private static ModelResourceLocation of(final String name, final EnumDyeColor color) {
		return of(Dyes.newerName(color) + "_" + name);
	}

	/** Where the model of the item {@code name} is. */
	public static ModelResourceLocation of(final String name) {
		return new ModelResourceLocation(VersionExtraMod.MOD_ID + ":" + name, VARIANT);
	}
}
