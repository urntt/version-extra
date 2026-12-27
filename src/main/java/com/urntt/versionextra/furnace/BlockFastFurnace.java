package com.urntt.versionextra.furnace;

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
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A blast furnace or a smoker. In contrast to 1.8.9's furnace, a burning one is the same block. */
public final class BlockFastFurnace extends BlockContainer {
	public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
	public static final PropertyBool LIT = PropertyBool.create("lit");
	private static final int FACING_BITS = 3;
	private static final int LIT_BIT = 4;
	private static final int LIGHT = 13;
	/** Blocks with a tile entity are drawn from their model only if they say so. */
	private static final int FROM_MODEL = 3;
	private static final double SOUND_CHANCE = 0.1;
	/** How far from the middle the smoke of a blast furnace rises before its front, and across which width and height. */
	private static final double FRONT = 0.52;
	private static final double SMOKE_WIDTH = 0.6;
	private static final double SMOKE_HEIGHT = 9.0 / 16.0;
	private static final double ABOVE = 1.1;

	private final FastFurnace kind;

	public BlockFastFurnace(final FastFurnace kind) {
		super(Material.rock);
		this.kind = kind;
		this.setStepSound(soundTypeStone);
		this.setHarvestLevel("pickaxe", 0);
		this.setCreativeTab(CreativeTabs.tabDecorations);
		this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(LIT, false));
	}

	public FastFurnace kind() {
		return this.kind;
	}

	@Override
	protected BlockState createBlockState() {
		return new BlockState(this, FACING, LIT);
	}

	@Override
	public IBlockState getStateFromMeta(final int meta) {
		return this.getDefaultState().withProperty(FACING, EnumFacing.getHorizontal(meta & FACING_BITS)).withProperty(LIT, (meta & LIT_BIT) != 0);
	}

	@Override
	public int getMetaFromState(final IBlockState state) {
		return state.getValue(FACING).getHorizontalIndex() | (state.getValue(LIT) ? LIT_BIT : 0);
	}

	@Override
	public int getLightValue(final IBlockAccess world, final BlockPos pos) {
		IBlockState state = world.getBlockState(pos);
		return state.getBlock() == this && state.getValue(LIT) ? LIGHT : 0;
	}

	@Override
	public IBlockState onBlockPlaced(final World world, final BlockPos pos, final EnumFacing side, final float hitX, final float hitY,
			final float hitZ, final int meta, final EntityLivingBase placer) {
		return this.getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
	}

	@Override
	public void onBlockPlacedBy(final World world, final BlockPos pos, final IBlockState state, final EntityLivingBase placer, final ItemStack stack) {
		TileEntity furnace = world.getTileEntity(pos);
		if (stack.hasDisplayName() && furnace instanceof TileEntityFastFurnace) {
			((TileEntityFastFurnace) furnace).setCustomName(stack.getDisplayName());
		}
	}

	@Override
	public TileEntity createNewTileEntity(final World world, final int meta) {
		return new TileEntityFastFurnace(this.kind);
	}

	@Override
	public int getRenderType() {
		return FROM_MODEL;
	}

	@Override
	public boolean onBlockActivated(final World world, final BlockPos pos, final IBlockState state, final EntityPlayer player, final EnumFacing side,
			final float hitX, final float hitY, final float hitZ) {
		TileEntity furnace = world.getTileEntity(pos);
		if (!world.isRemote && furnace instanceof TileEntityFastFurnace) {
			player.displayGUIChest((TileEntityFastFurnace) furnace);
		}
		return true;
	}

	@Override
	public void breakBlock(final World world, final BlockPos pos, final IBlockState state) {
		TileEntity furnace = world.getTileEntity(pos);
		if (furnace instanceof TileEntityFastFurnace) {
			InventoryHelper.dropInventoryItems(world, pos, (TileEntityFastFurnace) furnace);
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

	@Override
	@SideOnly(Side.CLIENT)
	public void randomDisplayTick(final World world, final BlockPos pos, final IBlockState state, final Random random) {
		if (!state.getValue(LIT)) {
			return;
		}
		double x = pos.getX() + 0.5;
		double y = pos.getY();
		double z = pos.getZ() + 0.5;
		if (random.nextDouble() < SOUND_CHANCE) {
			world.playSound(x, y, z, this.kind.sound(), 1.0F, 1.0F, false);
		}
		if (this.kind == FastFurnace.SMOKER) {
			world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, x, y + ABOVE, z, 0.0, 0.0, 0.0);
			return;
		}
		EnumFacing facing = state.getValue(FACING);
		double across = random.nextDouble() * SMOKE_WIDTH - SMOKE_WIDTH / 2.0;
		boolean isAlongX = facing.getAxis() == EnumFacing.Axis.X;
		world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, x + (isAlongX ? facing.getFrontOffsetX() * FRONT : across),
				y + random.nextDouble() * SMOKE_HEIGHT, z + (isAlongX ? across : facing.getFrontOffsetZ() * FRONT), 0.0, 0.0, 0.0);
	}
}
