package com.urntt.versionextra.smithing;

import com.urntt.versionextra.gui.ExtraGuis;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/** The smithing table. */
public final class BlockSmithingTable extends Block {
	public BlockSmithingTable() {
		super(Material.wood);
		this.setStepSound(soundTypeWood);
		this.setCreativeTab(CreativeTabs.tabDecorations);
	}

	@Override
	public boolean onBlockActivated(final World world, final BlockPos pos, final IBlockState state, final EntityPlayer player, final EnumFacing side,
			final float hitX, final float hitY, final float hitZ) {
		if (!world.isRemote) {
			ExtraGuis.open(player, ExtraGuis.SMITHING_TABLE, pos);
		}
		return true;
	}
}
