package com.urntt.versionextra.copper;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.item.ExtraItems;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.EnumHelper;

/** What everything made of copper has in common ({@code ToolMaterial.COPPER}, {@code ArmorMaterials.COPPER}). */
public final class Copper {
	private static final String NAME = "COPPER";
	/** It is faster and lasts longer than stone, but digs nothing that stone does not. */
	public static final Item.ToolMaterial TOOLS = EnumHelper.addToolMaterial(NAME, Item.ToolMaterial.STONE.getHarvestLevel(), 190, 5.0F, 1.0F, 13);
	/** From the head down. */
	public static final ItemArmor.ArmorMaterial ARMOR = EnumHelper.addArmorMaterial(NAME, VersionExtraMod.MOD_ID + ":copper", 11,
			new int[] {2, 4, 3, 1}, 8);

	private Copper() {
	}

	/** Called when all items exist. */
	public static void register() {
		TOOLS.setRepairItem(new ItemStack(ExtraItems.COPPER_INGOT));
		ARMOR.customCraftingMaterial = ExtraItems.COPPER_INGOT;
	}
}
