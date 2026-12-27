package com.urntt.versionextra.barrel;

import com.urntt.versionextra.block.Looks;
import java.util.Random;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/** A barrel, which holds as much as a chest and also opens under a block. */
public final class BlockBarrel extends BlockContainer {
	public static final PropertyDirection FACING = PropertyDirection.create("facing");
	public static final PropertyBool OPEN = PropertyBool.create("open");
	private static final int FACING_BITS = 7;
	private static final int OPEN_BIT = 8;
	/** Blocks with a tile entity are drawn from their model only if they say so. */
	private static final int FROM_MODEL = 3;

	public BlockBarrel() {
		super(Material.wood);
		this.setStepSound(soundTypeWood);
		this.setHarvestLevel("axe", 0);
		this.setCreativeTab(CreativeTabs.tabDecorations);
		this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(OPEN, false));
	}

	@Override
	protected BlockState createBlockState() {
		return new BlockState(this, FACING, OPEN);
	}

	@Override
	public IBlockState getStateFromMeta(final int meta) {
		return this.getDefaultState().withProperty(FACING, EnumFacing.getFront(meta & FACING_BITS)).withProperty(OPEN, (meta & OPEN_BIT) != 0);
	}

	@Override
	public int getMetaFromState(final IBlockState state) {
		return state.getValue(FACING).getIndex() | (state.getValue(OPEN) ? OPEN_BIT : 0);
	}

	@Override
	public IBlockState onBlockPlaced(final World world, final BlockPos pos, final EnumFacing side, final float hitX, final float hitY,
			final float hitZ, final int meta, final EntityLivingBase placer) {
		return this.getDefaultState().withProperty(FACING, Looks.nearest(placer).getOpposite());
	}

	@Override
	public void onBlockPlacedBy(final World world, final BlockPos pos, final IBlockState state, final EntityLivingBase placer, final ItemStack stack) {
		TileEntity barrel = world.getTileEntity(pos);
		if (stack.hasDisplayName() && barrel instanceof TileEntityBarrel) {
			((TileEntityBarrel) barrel).setCustomName(stack.getDisplayName());
		}
	}

	@Override
	public TileEntity createNewTileEntity(final World world, final int meta) {
		return new TileEntityBarrel();
	}

	@Override
	public int getRenderType() {
		return FROM_MODEL;
	}

	@Override
	public boolean onBlockActivated(final World world, final BlockPos pos, final IBlockState state, final EntityPlayer player, final EnumFacing side,
			final float hitX, final float hitY, final float hitZ) {
		TileEntity barrel = world.getTileEntity(pos);
		if (!world.isRemote && barrel instanceof TileEntityBarrel) {
			player.displayGUIChest((TileEntityBarrel) barrel);
		}
		return true;
	}

	@Override
	public void updateTick(final World world, final BlockPos pos, final IBlockState state, final Random random) {
		TileEntity barrel = world.getTileEntity(pos);
		if (!world.isRemote && barrel instanceof TileEntityBarrel) {
			((TileEntityBarrel) barrel).check();
		}
	}

	@Override
	public void breakBlock(final World world, final BlockPos pos, final IBlockState state) {
		TileEntity barrel = world.getTileEntity(pos);
		if (barrel instanceof TileEntityBarrel) {
			InventoryHelper.dropInventoryItems(world, pos, (TileEntityBarrel) barrel);
			world.updateComparatorOutputLevel(pos, this);
		}
		super.breakBlock(world, pos, state);
	}

	@Override
	public boolean hasComparatorInputOverride() {
		return true;
	}

	@Override
	public int getComparatorInputOverride(final World world, final BlockPos pos) {
		return Container.calcRedstone(world.getTileEntity(pos));
	}
}
