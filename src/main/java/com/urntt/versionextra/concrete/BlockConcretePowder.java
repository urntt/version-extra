package com.urntt.versionextra.concrete;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.height.Heights;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockColored;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Concrete powder, which falls like sand, and which water turns into concrete. Its 16 colors are one block. */
public final class BlockConcretePowder extends BlockFalling {
	public static final PropertyEnum<EnumDyeColor> COLOR = BlockColored.COLOR;
	/** Falling powder is looked for in the water it passed if it moves by more than a block in a tick. */
	private static final double FAST = 1.0;

	public BlockConcretePowder() {
		super(Material.sand);
		this.setStepSound(soundTypeSand);
		this.setHarvestLevel("shovel", 0);
		this.setCreativeTab(CreativeTabs.tabBlock);
		this.setDefaultState(this.blockState.getBaseState().withProperty(COLOR, EnumDyeColor.WHITE));
	}

	@Override
	protected BlockState createBlockState() {
		return new BlockState(this, COLOR);
	}

	@Override
	public IBlockState getStateFromMeta(final int meta) {
		return this.getDefaultState().withProperty(COLOR, EnumDyeColor.byMetadata(meta));
	}

	@Override
	public int getMetaFromState(final IBlockState state) {
		return state.getValue(COLOR).getMetadata();
	}

	@Override
	public int damageDropped(final IBlockState state) {
		return this.getMetaFromState(state);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void getSubBlocks(final Item item, final CreativeTabs tab, final List<ItemStack> stacks) {
		for (EnumDyeColor color : EnumDyeColor.values()) {
			stacks.add(new ItemStack(item, 1, color.getMetadata()));
		}
	}

	@Override
	public MapColor getMapColor(final IBlockState state) {
		return state.getValue(COLOR).getMapColor();
	}

	@Override
	public IBlockState onBlockPlaced(final World world, final BlockPos pos, final EnumFacing side, final float hitX, final float hitY,
			final float hitZ, final int meta, final EntityLivingBase placer) {
		IBlockState powder = this.getStateFromMeta(meta);
		return isWater(world, pos) || touchesWater(world, pos) ? concrete(powder) : powder;
	}

	@Override
	public void onNeighborBlockChange(final World world, final BlockPos pos, final IBlockState state, final Block neighbor) {
		if (touchesWater(world, pos)) {
			world.setBlockState(pos, concrete(state));
		} else {
			super.onNeighborBlockChange(world, pos, state, neighbor);
		}
	}

	@Override
	public void onEndFalling(final World world, final BlockPos pos) {
		if (touchesWater(world, pos)) {
			world.setBlockState(pos, concrete(world.getBlockState(pos)));
		}
	}

	/** Where too little is loaded around it, 1.8.9 moves a falling block down at once, but as one of the default color. */
	@Override
	public void updateTick(final World world, final BlockPos pos, final IBlockState state, final Random random) {
		super.updateTick(world, pos, state, random);
		if (!world.isRemote && world.isAirBlock(pos)) {
			BlockPos below = pos.down();
			while (Heights.isInside(world, below.getY()) && canFallInto(world, below)) {
				below = below.down();
			}
			if (world.getBlockState(below).getBlock() == this) {
				world.setBlockState(below, state);
				this.onEndFalling(world, below);
			}
		}
	}

	/** Turns falling powder that is in water, or that just passed the surface of some, into concrete there. */
	public static boolean landInWater(final EntityFallingBlock falling) {
		World world = falling.worldObj;
		IBlockState powder = falling.getBlock();
		if (powder.getBlock() != ExtraBlocks.CONCRETE_POWDER) {
			return false;
		}
		BlockPos pos = new BlockPos(falling);
		boolean isInWater = isWater(world, pos);
		Vec3 end = falling.getPositionVector();
		Vec3 start = new Vec3(falling.prevPosX, falling.prevPosY, falling.prevPosZ);
		if (start.squareDistanceTo(end) > FAST) {
			MovingObjectPosition passed = world.rayTraceBlocks(start, end, true);
			if (passed != null && isWater(world, passed.getBlockPos())) {
				pos = passed.getBlockPos();
				isInWater = true;
			}
		}
		if (isInWater) {
			falling.setDead();
			world.setBlockState(pos, concrete(powder));
		}
		return isInWater;
	}

	private static IBlockState concrete(final IBlockState powder) {
		return ExtraBlocks.CONCRETE.getDefaultState().withProperty(BlockColored.COLOR, powder.getValue(COLOR));
	}

	/** Whether there is water on one of its sides or on top of it. Water below it does nothing. */
	private static boolean touchesWater(final World world, final BlockPos pos) {
		for (EnumFacing side : EnumFacing.values()) {
			if (side != EnumFacing.DOWN && isWater(world, pos.offset(side))) {
				return true;
			}
		}
		return false;
	}

	private static boolean isWater(final World world, final BlockPos pos) {
		return world.getBlockState(pos).getBlock().getMaterial() == Material.water;
	}
}
