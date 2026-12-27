package com.urntt.versionextra.crossbow;

import com.urntt.versionextra.shield.Fire;
import com.urntt.versionextra.compat.VersionForge;
import com.urntt.versionextra.sound.ExtraSounds;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.network.play.server.S2BPacketChangeGameState;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

/**
 * What an arrow that goes through entities hits, on the server ({@code AbstractArrow.stepMoveAndHit}). 1.8.9's arrows hit at most
 * one in each tick.
 */
public final class PiercingFlight {
	private static final double MARGIN = 0.3;
	private static final int FIRE_SECONDS = 5;
	private static final double THROWN_BACK = -0.1F;
	private static final float DRAG = 0.99F;
	private static final float GRAVITY = 0.05F;
	private static final float KNOCKBACK = 0.6F;
	/** The number of what tells shooters that they hit someone. */
	private static final int HIT_SOUND = 6;

	private final EntityArrow arrow;
	/** The ids of those whom it went through. */
	private final Set<Integer> hit = new HashSet<>();

	public PiercingFlight(final EntityArrow arrow) {
		this.arrow = arrow;
	}

	/**
	 * Hits everything on the way of this tick.
	 *
	 * @param canHitShooter whether it has flown for long enough
	 * @return whether that ends the way, so that it does not reach the block behind
	 */
	public boolean fly(final int piercing, final int knockback, final boolean canHitShooter) {
		EntityArrow arrow = this.arrow;
		Vec3 start = arrow.getPositionVector();
		Vec3 end = start.addVector(arrow.motionX, arrow.motionY, arrow.motionZ);
		MovingObjectPosition block = arrow.worldObj.rayTraceBlocks(start, end, false, true, false);
		if (block != null) {
			end = block.hitVec;
		}
		List<Entity> near = arrow.worldObj.getEntitiesWithinAABBExcludingEntity(arrow,
				arrow.getEntityBoundingBox().addCoord(arrow.motionX, arrow.motionY, arrow.motionZ).expand(1.0, 1.0, 1.0));
		near.sort(Comparator.comparingDouble(entity -> start.squareDistanceTo(entity.getPositionVector())));
		for (Entity entity : near) {
			MovingObjectPosition target = this.canHit(entity, canHitShooter)
					? entity.getEntityBoundingBox().expand(MARGIN, MARGIN, MARGIN).calculateIntercept(start, end) : null;
			if (target == null) {
				continue;
			}
			if (this.hit.size() > piercing) {
				arrow.setDead();
				return true;
			}
			this.hit.add(entity.getEntityId());
			if (!this.hurt(entity, knockback)) {
				this.goBack(target.hitVec);
				return true;
			}
		}
		return false;
	}

	private boolean canHit(final Entity entity, final boolean canHitShooter) {
		Entity shooter = this.arrow.shootingEntity;
		if (!entity.canBeCollidedWith() || entity == shooter && !canHitShooter || this.hit.contains(entity.getEntityId())) {
			return false;
		}
		return !(entity instanceof EntityPlayer) || !((EntityPlayer) entity).capabilities.disableDamage
				&& (!(shooter instanceof EntityPlayer) || ((EntityPlayer) shooter).canAttackPlayer((EntityPlayer) entity));
	}

	/** As 1.8.9's arrows do, except that it does not stick in anyone. */
	private boolean hurt(final Entity entity, final int knockback) {
		EntityArrow arrow = this.arrow;
		Entity shooter = arrow.shootingEntity;
		double speed = Math.sqrt(arrow.motionX * arrow.motionX + arrow.motionY * arrow.motionY + arrow.motionZ * arrow.motionZ);
		int damage = MathHelper.ceiling_double_int(speed * arrow.getDamage());
		if (arrow.getIsCritical()) {
			damage += arrow.worldObj.rand.nextInt(damage / 2 + 2);
		}
		int fire = Fire.ticks(entity);
		if (arrow.isBurning() && !(entity instanceof EntityEnderman)) {
			entity.setFire(FIRE_SECONDS);
		}
		if (!entity.attackEntityFrom(DamageSource.causeArrowDamage(arrow, shooter == null ? arrow : shooter), damage)) {
			Fire.set(entity, fire);
			return false;
		}
		if (entity instanceof EntityLivingBase) {
			EntityLivingBase victim = (EntityLivingBase) entity;
			double horizontal = Math.sqrt(arrow.motionX * arrow.motionX + arrow.motionZ * arrow.motionZ);
			if (knockback > 0 && horizontal > 0.0) {
				victim.addVelocity(arrow.motionX * knockback * KNOCKBACK / horizontal, 0.1, arrow.motionZ * knockback * KNOCKBACK / horizontal);
			}
			if (shooter instanceof EntityLivingBase) {
				EnchantmentHelper.applyThornEnchantments(victim, shooter);
				EnchantmentHelper.applyArthropodEnchantments((EntityLivingBase) shooter, victim);
			}
			VersionForge.affect(arrow, victim);
			if (victim instanceof EntityPlayer && victim != shooter && shooter instanceof EntityPlayerMP) {
				((EntityPlayerMP) shooter).playerNetServerHandler.sendPacket(new S2BPacketChangeGameState(HIT_SOUND, 0.0F));
			}
		}
		arrow.playSound(ExtraSounds.CROSSBOW_HIT, 1.0F, 1.2F / (arrow.worldObj.rand.nextFloat() * 0.2F + 0.9F));
		return true;
	}

	/** Falls back from {@code place}, where it hurt nobody. */
	private void goBack(final Vec3 place) {
		EntityArrow arrow = this.arrow;
		arrow.setPosition(place.xCoord, place.yCoord, place.zCoord);
		arrow.motionX *= THROWN_BACK * DRAG;
		arrow.motionY = arrow.motionY * THROWN_BACK * DRAG - GRAVITY;
		arrow.motionZ *= THROWN_BACK * DRAG;
		arrow.rotationYaw += 180.0F;
		arrow.prevRotationYaw += 180.0F;
		arrow.velocityChanged = true;
	}
}
