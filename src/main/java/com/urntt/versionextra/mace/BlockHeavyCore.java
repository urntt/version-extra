package com.urntt.versionextra.mace;

import com.urntt.versionextra.sound.ExtraSounds;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;

/** What the head of a mace is made of: a heavy cube, half as wide as a block. */
public final class BlockHeavyCore extends Block {
	public BlockHeavyCore() {
		// It drops without a tool.
		super(Material.ground, MapColor.ironColor);
		this.setStepSound(ExtraSounds.HEAVY_CORE);
		this.setHarvestLevel("pickaxe", 0);
		this.setCreativeTab(CreativeTabs.tabCombat);
		this.setBlockBounds(0.25F, 0.0F, 0.25F, 0.75F, 0.5F, 0.75F);
	}

	@Override
	public boolean isOpaqueCube() {
		return false;
	}

	@Override
	public boolean isFullCube() {
		return false;
	}
}
