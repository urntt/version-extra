package com.urntt.versionextra.crossbow;

import com.urntt.versionextra.projectile.BlockHits;
import com.urntt.versionextra.projectile.Flight;
import com.urntt.versionextra.projectile.HurtingRocket;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.IThrowableEntity;

/** A firework rocket out of a crossbow, which flies straight on ({@code FireworkRocketEntity} shot at an angle). */
public final class EntityCrossbowRocket extends HurtingRocket implements IThrowableEntity {
	private EntityLivingBase shooter;
	private boolean hasLeftShooter;

	/** For the game. */
	public EntityCrossbowRocket(final World world) {
		super(world);
	}

	EntityCrossbowRocket(final World world, final double x, final double y, final double z, final ItemStack stack, final EntityLivingBase shooter) {
		super(world, x, y, z, stack);
		this.shooter = shooter;
	}

	/** Forge asks for it, to tell clients. */
	@Override
	public Entity getThrower() {
		return this.shooter;
	}

	@Override
	public void setThrower(final Entity thrower) {
		this.shooter = thrower instanceof EntityLivingBase ? (EntityLivingBase) thrower : null;
	}

	@Override
	protected EntityLivingBase shooter() {
		return this.shooter;
	}

	@Override
	public void onUpdate() {
		this.lastTickPosX = this.posX;
		this.lastTickPosY = this.posY;
		this.lastTickPosZ = this.posZ;
		this.onEntityUpdate();
		if (!this.hasLeftShooter) {
			this.hasLeftShooter = Flight.isAwayFrom(this, this.shooter);
		}
		MovingObjectPosition target = Flight.findTarget(this, entity -> this.hasLeftShooter || !Flight.rideTogether(entity, this.shooter));
		double x = this.motionX;
		double y = this.motionY;
		double z = this.motionZ;
		this.moveEntity(x, y, z);
		// Without stars, it goes on pushing against what stops it.
		this.setVelocityBack(x, y, z);
		if (target != null) {
			if (!this.worldObj.isRemote && target.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
				BlockHits.hit(this, target);
			}
			this.hit(target);
		}
		this.turn();
		this.fly();
	}

	private void setVelocityBack(final double x, final double y, final double z) {
		this.motionX = x;
		this.motionY = y;
		this.motionZ = z;
	}

	private void turn() {
		double horizontal = Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ);
		this.prevRotationYaw = this.rotationYaw;
		this.prevRotationPitch = this.rotationPitch;
		this.rotationYaw = (float) Math.toDegrees(MathHelper.atan2(this.motionX, this.motionZ));
		this.rotationPitch = (float) Math.toDegrees(MathHelper.atan2(this.motionY, horizontal));
	}
}
