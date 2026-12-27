package com.urntt.versionextra.ore;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;

/** The block that nine pieces of a raw ore make. */
public final class BlockOfRawOre extends Block {
	/** The {@code tools} are the weakest that get it. */
	public BlockOfRawOre(final MapColor color, final Item.ToolMaterial tools) {
		super(Material.rock, color);
		this.setHarvestLevel("pickaxe", tools.getHarvestLevel());
		this.setStepSound(soundTypePiston);
		this.setCreativeTab(CreativeTabs.tabBlock);
	}
}
