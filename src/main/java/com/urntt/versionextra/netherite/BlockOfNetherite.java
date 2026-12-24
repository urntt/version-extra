package com.urntt.versionextra.netherite;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;

/** Ancient debris, and the block that nine ingots make. */
public final class BlockOfNetherite extends Block {
	private final boolean isBeaconBase;

	public BlockOfNetherite(final SoundType sounds, final boolean isBeaconBase) {
		super(isBeaconBase ? Material.iron : Material.rock, MapColor.blackColor);
		this.isBeaconBase = isBeaconBase;
		this.setStepSound(sounds);
		this.setHarvestLevel("pickaxe", Item.ToolMaterial.EMERALD.getHarvestLevel());
		this.setCreativeTab(CreativeTabs.tabBlock);
	}

	@Override
	public boolean isBeaconBase(final IBlockAccess blocks, final BlockPos pos, final BlockPos beacon) {
		return this.isBeaconBase;
	}
}
