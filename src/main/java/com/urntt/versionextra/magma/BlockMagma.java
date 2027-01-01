package com.urntt.versionextra.magma;

import com.urntt.versionextra.compat.VersionForge;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Magma, which hurts who walks on it upright ({@code MagmaBlock}). */
public final class BlockMagma extends Block {
	private static final DamageSource HOT_FLOOR = new DamageSource("hotFloor").setFireDamage();
	private static final float DAMAGE = 1.0F;
	private static final float LIGHT = 3.0F / 15.0F;
	/** The brightest light, from the sky and from blocks. */
	private static final int FULL_BRIGHTNESS = 15 << 20 | 15 << 4;

	public BlockMagma() {
		super(Material.rock, MapColor.netherrackColor);
		this.setStepSound(soundTypePiston);
		this.setHarvestLevel("pickaxe", 0);
		this.setLightLevel(LIGHT);
		this.setCreativeTab(CreativeTabs.tabBlock);
	}

	/** Called when {@code entity} walks or stands on the block, except for players who sneak. */
	@Override
	public void onEntityCollidedWithBlock(final World world, final BlockPos pos, final Entity entity) {
		if (entity instanceof EntityLivingBase && !entity.isImmuneToFire() && !VersionForge.standsHeat((EntityLivingBase) entity)) {
			entity.attackEntityFrom(HOT_FLOOR, DAMAGE);
		}
	}

	@Override
	public boolean isFireSource(final World world, final BlockPos pos, final EnumFacing side) {
		return side == EnumFacing.UP;
	}

	/** It glows, however dark it is around it. */
	@Override
	@SideOnly(Side.CLIENT)
	public int getMixedBrightnessForBlock(final IBlockAccess world, final BlockPos pos) {
		return FULL_BRIGHTNESS;
	}

	/** Only lets mobs appear on magma that do not burn. */
	public static final class Spawns {
		@SubscribeEvent
		public void onSpawn(final LivingSpawnEvent.CheckSpawn event) {
			IBlockState below = event.world.getBlockState(new BlockPos(event.x, event.y, event.z).down());
			if (below.getBlock() instanceof BlockMagma && !event.entityLiving.isImmuneToFire()) {
				event.setResult(Event.Result.DENY);
			}
		}
	}
}
