package com.urntt.versionextra.shulker;

import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** A shulker box, which keeps what is in it when someone breaks it ({@code ShulkerBoxBlock}). */
public final class BlockShulkerBox extends BlockContainer {
	public static final PropertyDirection FACING = PropertyDirection.create("facing");
	/** Rock that comes off without a tool. */
	private static final Material SHELL = new Material(MapColor.purpleColor);
	/** The numbers that 1.8.9 has for blocks that pistons break and for those that only a tile entity's renderer draws. */
	private static final int BREAKS_WHEN_PUSHED = 1;
	private static final int DRAWN_BY_RENDERER = 2;

	private final EnumDyeColor color;

	/** Its {@code color}, or {@code null} for the one without dye. */
	public BlockShulkerBox(final EnumDyeColor color) {
		super(SHELL);
		this.color = color;
		this.setHarvestLevel("pickaxe", 0);
		this.setLightOpacity(1);
		this.setCreativeTab(CreativeTabs.tabDecorations);
		this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.UP));
	}

	public EnumDyeColor color() {
		return this.color;
	}

	@Override
	protected BlockState createBlockState() {
		return new BlockState(this, FACING);
	}

	@Override
	public IBlockState getStateFromMeta(final int meta) {
		return this.getDefaultState().withProperty(FACING, EnumFacing.getFront(meta));
	}

	@Override
	public int getMetaFromState(final IBlockState state) {
		return state.getValue(FACING).getIndex();
	}

	@Override
	public MapColor getMapColor(final IBlockState state) {
		return this.color == null ? super.getMapColor(state) : this.color.getMapColor();
	}

	@Override
	public TileEntity createNewTileEntity(final World world, final int meta) {
		return new TileEntityShulkerBox();
	}

	private static TileEntityShulkerBox box(final IBlockAccess world, final BlockPos pos) {
		TileEntity box = world.getTileEntity(pos);
		return box instanceof TileEntityShulkerBox ? (TileEntityShulkerBox) box : null;
	}

	private static boolean isClosed(final IBlockAccess world, final BlockPos pos) {
		TileEntityShulkerBox box = box(world, pos);
		return box == null || box.isClosed();
	}

	// How it looks and what it is to others --------------------------------------------------------------------------------

	@Override
	public int getRenderType() {
		return DRAWN_BY_RENDERER;
	}

	@Override
	public boolean isOpaqueCube() {
		return false;
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	/** Only while it is closed. */
	@Override
	public boolean isNormalCube(final IBlockAccess world, final BlockPos pos) {
		return isClosed(world, pos);
	}

	@Override
	public boolean shouldCheckWeakPower(final IBlockAccess world, final BlockPos pos, final EnumFacing side) {
		return isClosed(world, pos);
	}

	/** While it is open, only its bottom holds things. */
	@Override
	public boolean isSideSolid(final IBlockAccess world, final BlockPos pos, final EnumFacing side) {
		IBlockState state = world.getBlockState(pos);
		return isClosed(world, pos) || state.getBlock() == this && side == state.getValue(FACING).getOpposite();
	}

	@Override
	public int getMobilityFlag() {
		return BREAKS_WHEN_PUSHED;
	}

	@Override
	public void setBlockBoundsBasedOnState(final IBlockAccess world, final BlockPos pos) {
		AxisAlignedBB shape = shape(world, pos, world.getBlockState(pos));
		this.setBlockBounds((float) shape.minX, (float) shape.minY, (float) shape.minZ, (float) shape.maxX, (float) shape.maxY, (float) shape.maxZ);
	}

	@Override
	public void setBlockBoundsForItemRender() {
		this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
	}

	@Override
	public AxisAlignedBB getCollisionBoundingBox(final World world, final BlockPos pos, final IBlockState state) {
		return shape(world, pos, state).offset(pos.getX(), pos.getY(), pos.getZ());
	}

	@Override
	public AxisAlignedBB getSelectedBoundingBox(final World world, final BlockPos pos) {
		return this.getCollisionBoundingBox(world, pos, world.getBlockState(pos));
	}

	/** A whole block, which gets longer when the lid goes up. */
	private static AxisAlignedBB shape(final IBlockAccess world, final BlockPos pos, final IBlockState state) {
		TileEntityShulkerBox box = box(world, pos);
		return box == null || !(state.getBlock() instanceof BlockShulkerBox) ? new AxisAlignedBB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0)
				: Lid.box(state.getValue(FACING), box.lidHeight());
	}

	// What happens to it ---------------------------------------------------------------------------------------------------

	@Override
	public IBlockState onBlockPlaced(final World world, final BlockPos pos, final EnumFacing side, final float hitX, final float hitY,
			final float hitZ, final int meta, final EntityLivingBase placer) {
		return this.getDefaultState().withProperty(FACING, side);
	}

	@Override
	public void onBlockPlacedBy(final World world, final BlockPos pos, final IBlockState state, final EntityLivingBase placer, final ItemStack stack) {
		TileEntityShulkerBox box = box(world, pos);
		if (stack.hasDisplayName() && box != null) {
			box.setCustomName(stack.getDisplayName());
		}
	}

	@Override
	public boolean onBlockActivated(final World world, final BlockPos pos, final IBlockState state, final EntityPlayer player, final EnumFacing side,
			final float hitX, final float hitY, final float hitZ) {
		TileEntityShulkerBox box = box(world, pos);
		if (!world.isRemote && box != null && (!box.isClosed() || Lid.hasRoom(world, pos, state.getValue(FACING)))) {
			player.displayGUIChest(box);
		}
		return true;
	}

	/** Creative players get a box too if something is in it. */
	@Override
	public void onBlockHarvested(final World world, final BlockPos pos, final IBlockState state, final EntityPlayer player) {
		TileEntityShulkerBox box = box(world, pos);
		if (!world.isRemote && player.capabilities.isCreativeMode && box != null && !box.isEmpty()) {
			EntityItem item = new EntityItem(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, box.toItem());
			item.setDefaultPickupDelay();
			world.spawnEntityInWorld(item);
		}
		super.onBlockHarvested(world, pos, state, player);
	}

	/** When a player breaks it, it only goes after it dropped itself, since what it drops depends on what is in it. */
	@Override
	public boolean removedByPlayer(final World world, final BlockPos pos, final EntityPlayer player, final boolean willHarvest) {
		return willHarvest || super.removedByPlayer(world, pos, player, false);
	}

	@Override
	public void harvestBlock(final World world, final EntityPlayer player, final BlockPos pos, final IBlockState state, final TileEntity box) {
		super.harvestBlock(world, player, pos, state, box);
		world.setBlockToAir(pos);
	}

	/** Explosions always leave it. */
	@Override
	public void dropBlockAsItemWithChance(final World world, final BlockPos pos, final IBlockState state, final float chance, final int fortune) {
		super.dropBlockAsItemWithChance(world, pos, state, 1.0F, fortune);
	}

	@Override
	public List<ItemStack> getDrops(final IBlockAccess world, final BlockPos pos, final IBlockState state, final int fortune) {
		TileEntityShulkerBox box = box(world, pos);
		return Collections.singletonList(box == null ? new ItemStack(this) : box.toItem());
	}

	@Override
	public Item getItemDropped(final IBlockState state, final Random random, final int fortune) {
		return Item.getItemFromBlock(this);
	}

	@Override
	public int damageDropped(final IBlockState state) {
		return 0;
	}

	@Override
	public void breakBlock(final World world, final BlockPos pos, final IBlockState state) {
		world.updateComparatorOutputLevel(pos, this);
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
