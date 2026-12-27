package com.urntt.versionextra.projectile;

import com.urntt.versionextra.mixin.glide.RocketAccessor;
import java.util.List;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityFireworkRocket;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** A firework rocket that hits what is in its way, and whose stars hurt whoever is near ({@code FireworkRocketEntity}). */
public abstract class HurtingRocket extends EntityFireworkRocket {
	private static final double REACH = 5.0;
	private static final float DAMAGE = 5.0F;
	private static final float STAR_DAMAGE = 2.0F;
	private static final byte EXPLOSION = 17;
	private static final int FIREWORKS_DATA = 8;
	private static final int COMPOUND = 10;

	protected HurtingRocket(final World world) {
		super(world);
	}

	protected HurtingRocket(final World world, final double x, final double y, final double z, final ItemStack stack) {
		super(world, x, y, z, stack);
	}

	/** Whose doing it is, or {@code null}. */
	protected abstract EntityLivingBase shooter();

	/** Whom it pulls along and hurts the most, or {@code null}. */
	protected EntityLivingBase pulled() {
		return null;
	}

	/** Called for what is in the way: every entity ends the flight, and blocks do if there are stars to show. */
	protected final void hit(final MovingObjectPosition target) {
		if (!this.worldObj.isRemote && (target.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY || this.stars() > 0)) {
			this.explode();
		}
	}

	/** What the rocket does in each tick besides moving. */
	protected final void fly() {
		RocketAccessor rocket = (RocketAccessor) (Object) this;
		int age = rocket.versionextra$age();
		if (age == 0) {
			this.worldObj.playSoundAtEntity(this, "fireworks.launch", 3.0F, 1.0F);
		}
		rocket.versionextra$setAge(age + 1);
		if (this.worldObj.isRemote) {
			this.worldObj.spawnParticle(EnumParticleTypes.FIREWORKS_SPARK, this.posX, this.posY, this.posZ,
					this.rand.nextGaussian() * 0.05, -this.motionY * 0.5, this.rand.nextGaussian() * 0.05);
		} else if (!this.isDead && age + 1 > rocket.versionextra$lifetime()) {
			this.explode();
		}
	}

	private int stars() {
		ItemStack stack = this.dataWatcher.getWatchableObjectItemStack(FIREWORKS_DATA);
		NBTTagCompound tag = stack == null ? null : stack.getSubCompound("Fireworks", false);
		return tag == null ? 0 : tag.getTagList("Explosions", COMPOUND).tagCount();
	}

	private void explode() {
		this.worldObj.setEntityState(this, EXPLOSION);
		this.setDead();
		int stars = this.stars();
		if (stars == 0) {
			return;
		}
		DamageSource source = new EntityDamageSourceIndirect("fireworks", this, this.shooter()).setExplosion();
		float damage = DAMAGE + stars * STAR_DAMAGE;
		EntityLivingBase pulled = this.pulled();
		if (pulled != null) {
			pulled.attackEntityFrom(source, damage);
		}
		List<EntityLivingBase> near = this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class,
				this.getEntityBoundingBox().expand(REACH, REACH, REACH));
		for (EntityLivingBase entity : near) {
			double distance = this.getDistanceToEntity(entity);
			if (entity != pulled && distance <= REACH && this.sees(entity)) {
				entity.attackEntityFrom(source, damage * (float) Math.sqrt((REACH - distance) / REACH));
			}
		}
	}

	/** Whether no block is between the rocket and the feet or the middle of {@code entity}. */
	private boolean sees(final EntityLivingBase entity) {
		for (double part = 0.0; part < 1.0; part += 0.5) {
			Vec3 place = new Vec3(entity.posX, entity.posY + entity.height * part, entity.posZ);
			if (this.worldObj.rayTraceBlocks(this.getPositionVector(), place, false, true, false) == null) {
				return true;
			}
		}
		return false;
	}
}
