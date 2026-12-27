package com.urntt.versionextra.arrow;

import com.urntt.versionextra.compat.VersionForge;
import com.urntt.versionextra.mixin.arrow.ArrowAccessor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.IThrowableEntity;

/** An arrow that makes whom it hurts glow ({@code SpectralArrow}). 1.8.9 knows no glowing, but urntt/version-forge does. */
public final class EntitySpectralArrow extends EntityArrow implements IThrowableEntity {
	private static final String SAVED_TICKS = "Duration";
	private static final int NUMBER = 99;

	private int glowingTicks = 200;

	/** For the game. */
	public EntitySpectralArrow(final World world) {
		super(world);
	}

	public EntitySpectralArrow(final World world, final double x, final double y, final double z) {
		super(world, x, y, z);
	}

	public EntitySpectralArrow(final World world, final EntityLivingBase shooter, final float speed) {
		super(world, shooter, speed);
	}

	/** Forge asks for it, to tell clients. */
	@Override
	public Entity getThrower() {
		return this.shootingEntity;
	}

	@Override
	public void setThrower(final Entity thrower) {
		this.shootingEntity = thrower;
	}

	void hurt(final EntityLivingBase victim) {
		VersionForge.glow(victim, this.glowingTicks);
	}

	@Override
	public void onUpdate() {
		super.onUpdate();
		if (this.worldObj.isRemote && !((ArrowAccessor) (Object) this).versionextra$isInGround()) {
			this.worldObj.spawnParticle(EnumParticleTypes.SPELL, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0);
		}
	}

	@Override
	public void writeEntityToNBT(final NBTTagCompound tag) {
		super.writeEntityToNBT(tag);
		tag.setInteger(SAVED_TICKS, this.glowingTicks);
	}

	@Override
	public void readEntityFromNBT(final NBTTagCompound tag) {
		super.readEntityFromNBT(tag);
		if (tag.hasKey(SAVED_TICKS, NUMBER)) {
			this.glowingTicks = tag.getInteger(SAVED_TICKS);
		}
	}
}
