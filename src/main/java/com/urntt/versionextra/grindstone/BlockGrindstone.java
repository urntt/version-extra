package com.urntt.versionextra.grindstone;

import com.urntt.versionextra.gui.ExtraGuis;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The grindstone, which stands on the floor, hangs from the ceiling, or sticks out of a wall. */
public final class BlockGrindstone extends Block {
	public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
	public static final PropertyEnum<AttachFace> FACE = PropertyEnum.create("face", AttachFace.class);
	private static final int SIDES = 4;
	/** What pistons cannot move. */
	private static final int IMMOVABLE = 2;

	public BlockGrindstone() {
		super(Material.iron, MapColor.ironColor);
		this.setStepSound(soundTypeStone);
		this.setHarvestLevel("pickaxe", 0);
		this.setCreativeTab(CreativeTabs.tabDecorations);
		this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(FACE, AttachFace.WALL));
	}

	@Override
	protected BlockState createBlockState() {
		return new BlockState(this, FACING, FACE);
	}

	@Override
	public IBlockState getStateFromMeta(final int meta) {
		return this.getDefaultState().withProperty(FACING, EnumFacing.getHorizontal(meta % SIDES))
				.withProperty(FACE, AttachFace.values()[meta / SIDES % AttachFace.values().length]);
	}

	@Override
	public int getMetaFromState(final IBlockState state) {
		return state.getValue(FACING).getHorizontalIndex() + SIDES * state.getValue(FACE).ordinal();
	}

	/** It sticks to the block that was clicked, or to the one the player looks at if it takes the place of a plant. */
	@Override
	public IBlockState onBlockPlaced(final World world, final BlockPos pos, final EnumFacing side, final float hitX, final float hitY,
			final float hitZ, final int meta, final EntityLivingBase placer) {
		EnumFacing attached = world.isAirBlock(pos) ? side.getOpposite() : nearest(placer.rotationYaw, placer.rotationPitch);
		if (attached.getAxis() == EnumFacing.Axis.Y) {
			return this.getDefaultState().withProperty(FACING, placer.getHorizontalFacing())
					.withProperty(FACE, attached == EnumFacing.UP ? AttachFace.CEILING : AttachFace.FLOOR);
		}
		return this.getDefaultState().withProperty(FACING, attached.getOpposite()).withProperty(FACE, AttachFace.WALL);
	}

	/** The side that someone looks to the most. */
	private static EnumFacing nearest(final float yaw, final float pitch) {
		double across = Math.cos(Math.toRadians(pitch));
		return EnumFacing.getFacingFromVector((float) (-Math.sin(Math.toRadians(yaw)) * across), (float) -Math.sin(Math.toRadians(pitch)),
				(float) (Math.cos(Math.toRadians(yaw)) * across));
	}

	@Override
	public boolean onBlockActivated(final World world, final BlockPos pos, final IBlockState state, final EntityPlayer player, final EnumFacing side,
			final float hitX, final float hitY, final float hitZ) {
		if (!world.isRemote) {
			ExtraGuis.open(player, ExtraGuis.GRINDSTONE, pos);
		}
		return true;
	}

	@Override
	public void setBlockBoundsBasedOnState(final IBlockAccess blocks, final BlockPos pos) {
		AxisAlignedBB whole = GrindstoneShape.whole(blocks.getBlockState(pos));
		this.setBlockBounds((float) whole.minX, (float) whole.minY, (float) whole.minZ, (float) whole.maxX, (float) whole.maxY, (float) whole.maxZ);
	}

	@Override
	public void addCollisionBoxesToList(final World world, final BlockPos pos, final IBlockState state, final AxisAlignedBB mask,
			final List<AxisAlignedBB> boxes, final Entity entity) {
		for (AxisAlignedBB part : GrindstoneShape.parts(state)) {
			AxisAlignedBB box = part.offset(pos.getX(), pos.getY(), pos.getZ());
			if (box.intersectsWith(mask)) {
				boxes.add(box);
			}
		}
	}

	@Override
	public AxisAlignedBB getCollisionBoundingBox(final World world, final BlockPos pos, final IBlockState state) {
		return GrindstoneShape.whole(state).offset(pos.getX(), pos.getY(), pos.getZ());
	}

	@Override
	public MovingObjectPosition collisionRayTrace(final World world, final BlockPos pos, final Vec3 start, final Vec3 end) {
		Vec3 from = start.subtract(pos.getX(), pos.getY(), pos.getZ());
		Vec3 to = end.subtract(pos.getX(), pos.getY(), pos.getZ());
		MovingObjectPosition nearest = null;
		for (AxisAlignedBB part : GrindstoneShape.parts(world.getBlockState(pos))) {
			MovingObjectPosition hit = part.calculateIntercept(from, to);
			if (hit != null && (nearest == null || from.squareDistanceTo(hit.hitVec) < from.squareDistanceTo(nearest.hitVec))) {
				nearest = hit;
			}
		}
		return nearest == null ? null
				: new MovingObjectPosition(nearest.hitVec.addVector(pos.getX(), pos.getY(), pos.getZ()), nearest.sideHit, pos);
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
		return IMMOVABLE;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public EnumWorldBlockLayer getBlockLayer() {
		return EnumWorldBlockLayer.CUTOUT;
	}
}
