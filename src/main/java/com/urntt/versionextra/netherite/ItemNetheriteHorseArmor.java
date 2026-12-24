package com.urntt.versionextra.netherite;

import com.urntt.versionextra.VersionExtraMod;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;

/** The netherite horse armor. Horses tell their armor by numbers, of which vanilla has 1 to 3. */
public final class ItemNetheriteHorseArmor extends Item {
	public static final int INDEX = 4;
	/** What it protects from. */
	public static final int POINTS = 19;
	public static final String TEXTURE = VersionExtraMod.MOD_ID + ":textures/entity/horse/armor/horse_armor_netherite.png";
	/** A part of the names that the game gives to the looks of horses. */
	public static final String TEXTURE_NAME = "neo";

	public ItemNetheriteHorseArmor() {
		this.setMaxStackSize(1);
		this.setCreativeTab(CreativeTabs.tabMisc);
	}
}
