package com.urntt.versionextra.block;

import net.minecraft.block.BlockBreakable;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Glass that one can look through, but that lets no light pass, and that does not break without a trace. */
public final class BlockTintedGlass extends BlockBreakable {
	private static final int ALL_LIGHT = 15;

	public BlockTintedGlass() {
		super(Material.glass, false, MapColor.grayColor);
		this.setStepSound(soundTypeGlass);
		this.setLightOpacity(ALL_LIGHT);
		this.setCreativeTab(CreativeTabs.tabBlock);
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	/** As the game's glass. */
	@Override
	public boolean canPlaceTorchOnTop(final IBlockAccess blocks, final BlockPos pos) {
		return true;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public EnumWorldBlockLayer getBlockLayer() {
		return EnumWorldBlockLayer.TRANSLUCENT;
	}
}
