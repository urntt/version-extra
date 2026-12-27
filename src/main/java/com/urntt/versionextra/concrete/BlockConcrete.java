package com.urntt.versionextra.concrete;

import net.minecraft.block.BlockColored;
import net.minecraft.block.material.Material;

/** Concrete, whose 16 colors are one block. */
public final class BlockConcrete extends BlockColored {
	public BlockConcrete() {
		super(Material.rock);
		this.setHarvestLevel("pickaxe", 0);
	}
}
