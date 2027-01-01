package com.urntt.versionextra.campfire;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.compat.VersionForge;
import com.urntt.versionextra.projectile.Hittable;
import com.urntt.versionextra.sound.ExtraSounds;
import java.util.Random;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A campfire, on which four pieces of food cook without fuel ({@code CampfireBlock}). */
public final class BlockCampfire extends BlockContainer implements Hittable {
	public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
	public static final PropertyBool LIT = PropertyBool.create("lit");
	private static final int FACING_BITS = 3;
	private static final int LIT_BIT = 4;
	private static final int LIGHT = 15;
	private static final float HEIGHT = 7.0F / 16.0F;
	private static final float DAMAGE = 1.0F;
	private static final int CHARCOAL = 1;
	private static final int DROPPED = 2;
	/** Blocks with a tile entity are drawn from their model only if they say so. */
	private static final int FROM_MODEL = 3;
	/** The number by which 1.8.9 calls the sound of fire that goes out. */
	private static final int FIZZ = 1004;
	private static final int PUFFS = 20;
	private static final int CRACKLE_CHANCE = 10;
	private static final int SPARK_CHANCE = 5;
	private static final double SPARK_RISE = 5.0E-5;

	public BlockCampfire() {
		super(Material.wood);
		this.setStepSound(soundTypeWood);
		this.setHarvestLevel("axe", 0);
		this.setCreativeTab(CreativeTabs.tabDecorations);
		this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, HEIGHT, 1.0F);
		this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(LIT, true));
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

	/** One that is put into water does not burn. */
	@Override
	public IBlockState onBlockPlaced(final World world, final BlockPos pos, final EnumFacing side, final float hitX, final float hitY,
			final float hitZ, final int meta, final EntityLivingBase placer) {
		IBlockState replaced = world.getBlockState(pos);
		boolean isWater = replaced.getBlock() == Blocks.water && replaced.getBlock().getMetaFromState(replaced) == 0;
		return this.getDefaultState().withProperty(FACING, placer.getHorizontalFacing()).withProperty(LIT, !isWater);
	}

	@Override
	public TileEntity createNewTileEntity(final World world, final int meta) {
		return new TileEntityCampfire();
	}

	@Override
	public int getRenderType() {
		return FROM_MODEL;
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
	@SideOnly(Side.CLIENT)
	public EnumWorldBlockLayer getBlockLayer() {
		return EnumWorldBlockLayer.CUTOUT;
	}

	@Override
	public MapColor getMapColor(final IBlockState state) {
		return MapColor.obsidianColor;
	}

	@Override
	public int getLightValue(final IBlockAccess world, final BlockPos pos) {
		return isLit(world.getBlockState(pos)) ? LIGHT : 0;
	}

	public static boolean isLit(final IBlockState state) {
		return state.getBlock() == ExtraBlocks.CAMPFIRE && state.getValue(LIT);
	}

	/** Whether something that burns can light {@code state}. */
	static boolean canLight(final IBlockState state) {
		return state.getBlock() == ExtraBlocks.CAMPFIRE && !state.getValue(LIT);
	}

	static void setLit(final World world, final BlockPos pos, final boolean isLit) {
		world.setBlockState(pos, world.getBlockState(pos).withProperty(LIT, isLit));
	}

	/** Whether hay below it makes its smoke rise higher. */
	static boolean isSignal(final IBlockAccess world, final BlockPos pos) {
		return world.getBlockState(pos.down()).getBlock() == Blocks.hay_block;
	}

	@Override
	public boolean onBlockActivated(final World world, final BlockPos pos, final IBlockState state, final EntityPlayer player, final EnumFacing side,
			final float hitX, final float hitY, final float hitZ) {
		ItemStack held = player.getHeldItem();
		TileEntity campfire = world.getTileEntity(pos);
		if (held == null || !(campfire instanceof TileEntityCampfire)) {
			return false;
		}
		if (TileEntityCampfire.resultOf(held) != null) {
			if (!world.isRemote) {
				((TileEntityCampfire) campfire).add(held, player.capabilities.isCreativeMode);
			}
			return true;
		}
		Item item = held.getItem();
		if (state.getValue(LIT)) {
			return this.putOut(world, pos, player, held, item);
		}
		return this.light(world, pos, player, held, item);
	}

	private boolean putOut(final World world, final BlockPos pos, final EntityPlayer player, final ItemStack held, final Item item) {
		if (!(item instanceof ItemSpade) && item != Items.water_bucket) {
			return false;
		}
		if (world.isRemote) {
			for (int puff = 0; puff < PUFFS; puff++) {
				VersionExtraMod.proxy.showCampfireSmoke(world, pos, isSignal(world, pos), true);
			}
			return true;
		}
		world.playAuxSFX(FIZZ, pos, 0);
		setLit(world, pos, false);
		if (item instanceof ItemSpade) {
			held.damageItem(1, player);
		} else if (!player.capabilities.isCreativeMode) {
			player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(Items.bucket));
		}
		return true;
	}

	private boolean light(final World world, final BlockPos pos, final EntityPlayer player, final ItemStack held, final Item item) {
		if (item != Items.flint_and_steel && item != Items.fire_charge) {
			return false;
		}
		if (!world.isRemote) {
			boolean isCharge = item == Items.fire_charge;
			CampfireLighter.playSound(world, pos, isCharge);
			setLit(world, pos, true);
			if (!isCharge) {
				held.damageItem(1, player);
			} else if (!player.capabilities.isCreativeMode) {
				held.stackSize--;
			}
		}
		return true;
	}

	/** Burning arrows and the fireballs of blazes light it. */
	@Override
	public void onHit(final World world, final BlockPos pos, final IBlockState state, final Entity projectile) {
		if (projectile.isBurning() && canLight(state)) {
			setLit(world, pos, true);
		}
	}

	/** It hurts who stands on it, but does not set anyone on fire. */
	@Override
	public void onEntityCollidedWithBlock(final World world, final BlockPos pos, final IBlockState state, final Entity entity) {
		if (state.getValue(LIT) && entity instanceof EntityLivingBase && !entity.isImmuneToFire()
				&& !VersionForge.standsHeat((EntityLivingBase) entity)) {
			entity.attackEntityFrom(DamageSource.inFire, DAMAGE);
		}
	}

	@Override
	public void breakBlock(final World world, final BlockPos pos, final IBlockState state) {
		TileEntity campfire = world.getTileEntity(pos);
		if (campfire instanceof TileEntityCampfire) {
			((TileEntityCampfire) campfire).dropFood();
		}
		super.breakBlock(world, pos, state);
	}

	@Override
	public Item getItemDropped(final IBlockState state, final Random random, final int fortune) {
		return Items.coal;
	}

	@Override
	public int damageDropped(final IBlockState state) {
		return CHARCOAL;
	}

	@Override
	public int quantityDropped(final Random random) {
		return DROPPED;
	}

	@Override
	protected boolean canSilkHarvest() {
		return true;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public Item getItem(final World world, final BlockPos pos) {
		return Item.getItemFromBlock(this);
	}

	@Override
	public int getDamageValue(final World world, final BlockPos pos) {
		return 0;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void randomDisplayTick(final World world, final BlockPos pos, final IBlockState state, final Random random) {
		if (!state.getValue(LIT)) {
			return;
		}
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 0.5;
		double z = pos.getZ() + 0.5;
		if (random.nextInt(CRACKLE_CHANCE) == 0) {
			world.playSound(x, y, z, ExtraSounds.CAMPFIRE_CRACKLE, 0.5F + random.nextFloat(), random.nextFloat() * 0.7F + 0.6F, false);
		}
		if (random.nextInt(SPARK_CHANCE) == 0) {
			world.spawnParticle(EnumParticleTypes.LAVA, x, y, z, random.nextFloat() / 2.0F, SPARK_RISE, random.nextFloat() / 2.0F);
		}
	}
}
