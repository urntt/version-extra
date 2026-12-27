package com.urntt.versionextra.amethyst;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.block.Pushed;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.projectile.Hittable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** An amethyst cluster, or one of the three buds that it grows from. It sticks to the side of a solid block. */
public final class BlockAmethystCluster extends Block implements Hittable {
	public static final PropertyDirection FACING = PropertyDirection.create("facing");
	private static final float LIGHT = 15.0F;
	private static final int SHARDS = 2;
	private static final int SHARDS_WITH_PICKAXE = 4;

	/** How far it reaches out of the block, and how far its sides are from those of the block. */
	private final float height;
	private final float edge;

	/** Sizes are in sixteenths of a block. */
	public BlockAmethystCluster(final int height, final int width, final int light, final SoundType sounds) {
		// It drops something without a tool, and water does not wash it away.
		super(Material.glass, MapColor.purpleColor);
		this.height = height / 16.0F;
		this.edge = (16 - width) / 32.0F;
		this.setStepSound(sounds);
		this.setLightLevel(light / LIGHT);
		this.setHarvestLevel("pickaxe", 0);
		this.setCreativeTab(CreativeTabs.tabDecorations);
		this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.UP));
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
	public boolean canPlaceBlockOnSide(final World world, final BlockPos pos, final EnumFacing side) {
		return world.isSideSolid(pos.offset(side.getOpposite()), side);
	}

	@Override
	public IBlockState onBlockPlaced(final World world, final BlockPos pos, final EnumFacing side, final float hitX, final float hitY,
			final float hitZ, final int meta, final EntityLivingBase placer) {
		return this.getDefaultState().withProperty(FACING, side);
	}

	@Override
	public void onNeighborBlockChange(final World world, final BlockPos pos, final IBlockState state, final Block neighbor) {
		if (!world.isRemote && !this.canPlaceBlockOnSide(world, pos, state.getValue(FACING))) {
			world.destroyBlock(pos, true);
		}
	}

	/**
	 * Only the cluster drops shards: with a pickaxe four, and more with Fortune, as many times as ores do. The others drop
	 * nothing without Silk Touch.
	 */
	@Override
	public List<ItemStack> getDrops(final IBlockAccess blocks, final BlockPos pos, final IBlockState state, final int fortune) {
		List<ItemStack> drops = new ArrayList<>();
		if (this == ExtraBlocks.AMETHYST_CLUSTER) {
			EntityPlayer player = this.harvesters.get();
			ItemStack tool = player == null ? null : player.getHeldItem();
			boolean hasPickaxe = tool != null && tool.getItem().getToolClasses(tool).contains("pickaxe");
			Random random = blocks instanceof World ? ((World) blocks).rand : RANDOM;
			int count = hasPickaxe ? SHARDS_WITH_PICKAXE * Blocks.coal_ore.quantityDroppedWithBonus(fortune, random) : SHARDS;
			for (int shard = 0; shard < count; shard++) {
				drops.add(new ItemStack(ExtraItems.AMETHYST_SHARD));
			}
		}
		return drops;
	}

	@Override
	public boolean canSilkHarvest(final World world, final BlockPos pos, final IBlockState state, final EntityPlayer player) {
		return true;
	}

	@Override
	public void setBlockBoundsBasedOnState(final IBlockAccess blocks, final BlockPos pos) {
		IBlockState state = blocks.getBlockState(pos);
		if (state.getBlock() == this) {
			AxisAlignedBB shape = this.shape(state.getValue(FACING));
			this.setBlockBounds((float) shape.minX, (float) shape.minY, (float) shape.minZ, (float) shape.maxX, (float) shape.maxY, (float) shape.maxZ);
		}
	}

	@Override
	public AxisAlignedBB getCollisionBoundingBox(final World world, final BlockPos pos, final IBlockState state) {
		return this.shape(state.getValue(FACING)).offset(pos.getX(), pos.getY(), pos.getZ());
	}

	private AxisAlignedBB shape(final EnumFacing facing) {
		double start = this.edge;
		double end = 1.0 - this.edge;
		boolean isForward = facing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
		double base = isForward ? 0.0 : 1.0 - this.height;
		double tip = isForward ? this.height : 1.0;
		switch (facing.getAxis()) {
			case X:
				return new AxisAlignedBB(base, start, start, tip, end, end);
			case Y:
				return new AxisAlignedBB(start, base, start, end, tip, end);
			default:
				return new AxisAlignedBB(start, start, base, end, end, tip);
		}
	}

	@Override
	public boolean isOpaqueCube() {
		return false;
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	@Override
	public int getMobilityFlag() {
		return Pushed.BREAKS;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public EnumWorldBlockLayer getBlockLayer() {
		return EnumWorldBlockLayer.CUTOUT;
	}

	@Override
	public void onHit(final World world, final BlockPos pos, final IBlockState state, final Entity projectile) {
		Chimes.hit(world, pos);
	}
}
