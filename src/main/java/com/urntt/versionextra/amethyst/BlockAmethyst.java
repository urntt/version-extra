package com.urntt.versionextra.amethyst;

import com.urntt.versionextra.projectile.Hittable;
import com.urntt.versionextra.sound.ExtraSounds;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** A block of amethyst, which chimes when someone walks on it or something hits it. */
public class BlockAmethyst extends Block implements Hittable {
	public BlockAmethyst() {
		super(Material.rock, MapColor.purpleColor);
		this.setStepSound(ExtraSounds.AMETHYST_BLOCK);
		this.setHarvestLevel("pickaxe", 0);
		this.setCreativeTab(CreativeTabs.tabBlock);
	}

	@Override
	public final void onHit(final World world, final BlockPos pos, final IBlockState state, final Entity projectile) {
		Chimes.hit(world, pos);
	}
}
