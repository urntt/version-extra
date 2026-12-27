package com.urntt.versionextra.observer;

import com.urntt.versionextra.block.Looks;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** An observer, which gives a short redstone signal behind it when the block before it changes ({@code ObserverBlock}). */
public final class BlockObserver extends Block {
	public static final PropertyDirection FACING = PropertyDirection.create("facing");
	public static final PropertyBool POWERED = PropertyBool.create("powered");
	private static final int FACING_BITS = 7;
	private static final int POWERED_BIT = 8;
	/** How long it waits after a change, and how long its signal lasts. */
	private static final int TICKS = 2;
	private static final int STRENGTH = 15;
	private static final int SEND_TO_CLIENTS = 2;

	public BlockObserver() {
		super(Material.rock);
		this.setStepSound(soundTypeStone);
		this.setHarvestLevel("pickaxe", 0);
		this.setCreativeTab(CreativeTabs.tabRedstone);
		this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.SOUTH).withProperty(POWERED, false));
	}

	@Override
	protected BlockState createBlockState() {
		return new BlockState(this, FACING, POWERED);
	}

	@Override
	public IBlockState getStateFromMeta(final int meta) {
		return this.getDefaultState().withProperty(FACING, EnumFacing.getFront(meta & FACING_BITS)).withProperty(POWERED, (meta & POWERED_BIT) != 0);
	}

	@Override
	public int getMetaFromState(final IBlockState state) {
		return state.getValue(FACING).getIndex() | (state.getValue(POWERED) ? POWERED_BIT : 0);
	}

	/** It watches what the player looks at. */
	@Override
	public IBlockState onBlockPlaced(final World world, final BlockPos pos, final EnumFacing side, final float hitX, final float hitY,
			final float hitZ, final int meta, final EntityLivingBase placer) {
		return this.getDefaultState().withProperty(FACING, Looks.nearest(placer));
	}

	/** The block on its side {@code side} changed. */
	void notice(final World world, final BlockPos pos, final IBlockState state, final EnumFacing side) {
		if (state.getValue(FACING) == side) {
			this.start(world, pos, state);
		}
	}

	/** Gives a signal soon. A change that comes before that gives no other one. */
	void start(final World world, final BlockPos pos, final IBlockState state) {
		if (!state.getValue(POWERED)) {
			world.scheduleUpdate(pos, this, TICKS);
		}
	}

	@Override
	public void updateTick(final World world, final BlockPos pos, final IBlockState state, final Random random) {
		boolean isPowered = !state.getValue(POWERED);
		world.setBlockState(pos, state.withProperty(POWERED, isPowered), SEND_TO_CLIENTS);
		if (isPowered) {
			world.scheduleUpdate(pos, this, TICKS);
		}
		this.updateBehind(world, pos, state);
	}

	/** One that a piston moved while it gave a signal stops. */
	@Override
	public void onBlockAdded(final World world, final BlockPos pos, final IBlockState state) {
		if (!world.isRemote && state.getValue(POWERED)) {
			world.setBlockState(pos, state.withProperty(POWERED, false), SEND_TO_CLIENTS | Observers.SECRET);
			this.updateBehind(world, pos, state);
		}
	}

	@Override
	public void breakBlock(final World world, final BlockPos pos, final IBlockState state) {
		super.breakBlock(world, pos, state);
		if (state.getValue(POWERED)) {
			this.updateBehind(world, pos, state);
		}
	}

	private void updateBehind(final World world, final BlockPos pos, final IBlockState state) {
		EnumFacing facing = state.getValue(FACING);
		BlockPos behind = pos.offset(facing.getOpposite());
		world.notifyBlockOfStateChange(behind, this);
		world.notifyNeighborsOfStateExcept(behind, this, facing);
	}

	@Override
	public boolean canProvidePower() {
		return true;
	}

	@Override
	public boolean canConnectRedstone(final IBlockAccess world, final BlockPos pos, final EnumFacing side) {
		return side == world.getBlockState(pos).getValue(FACING);
	}

	/** The {@code side} is that of the block which asks to this one. */
	@Override
	public int getWeakPower(final IBlockAccess world, final BlockPos pos, final IBlockState state, final EnumFacing side) {
		return state.getValue(POWERED) && state.getValue(FACING) == side ? STRENGTH : 0;
	}

	@Override
	public int getStrongPower(final IBlockAccess world, final BlockPos pos, final IBlockState state, final EnumFacing side) {
		return this.getWeakPower(world, pos, state, side);
	}
}
