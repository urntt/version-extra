package com.urntt.versionextra.client.item;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.item.ItemElytra;
import net.minecraft.client.renderer.ItemMeshDefinition;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraftforge.client.model.ModelLoader;

/** Tells the game which model file each of the mod's items has: the one with the item's name, whatever its state. */
public final class ItemModels {
	private static final String VARIANT = "inventory";

	private ItemModels() {
	}

	public static void register() {
		ExtraItems.all().forEach((name, item) -> {
			if (item != ExtraItems.ELYTRA) {
				register(item, stack -> of(name), of(name));
			}
		});
		ExtraBlocks.all().forEach((name, block) -> register(Item.getItemFromBlock(block), stack -> of(name), of(name)));
		ModelResourceLocation whole = of("elytra");
		ModelResourceLocation broken = of("elytra_broken");
		register(ExtraItems.ELYTRA, stack -> ItemElytra.isUsable(stack) ? whole : broken, whole, broken);
	}

	private static void register(final Item item, final ItemMeshDefinition model, final ModelResourceLocation... all) {
		ModelBakery.registerItemVariants(item, all);
		ModelLoader.setCustomMeshDefinition(item, model);
	}

	/** Where the model of the item {@code name} is. */
	public static ModelResourceLocation of(final String name) {
		return new ModelResourceLocation(VersionExtraMod.MOD_ID + ":" + name, VARIANT);
	}
}
