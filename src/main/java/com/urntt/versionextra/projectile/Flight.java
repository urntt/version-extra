package com.urntt.versionextra.projectile;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** What is in the way of something that flies ({@code ProjectileUtil} and {@code Projectile}). */
public final class Flight {
	private static final double LARGEST_MARGIN = 0.3;
	private static final double GROWING_TICKS = 20.0;
	private static final double NEAR = 1.0;

	private Flight() {
	}

	/** What {@code projectile} hits in this tick, of the blocks and of those entities that it {@code canHit}, or {@code null}. */
	public static MovingObjectPosition findTarget(final Entity projectile, final Predicate<Entity> canHit) {
		World world = projectile.worldObj;
		Vec3 start = projectile.getPositionVector();
		Vec3 end = start.addVector(projectile.motionX, projectile.motionY, projectile.motionZ);
		MovingObjectPosition target = world.rayTraceBlocks(start, end, false, true, false);
		if (target != null) {
			end = target.hitVec;
		}
		// At first it only hits what is right in its way.
		double margin = MathHelper.clamp_double((projectile.ticksExisted - 2) / GROWING_TICKS, 0.0, LARGEST_MARGIN);
		double nearest = Double.MAX_VALUE;
		List<Entity> entities = world.getEntitiesInAABBexcluding(projectile, way(projectile), entity -> canBeHit(entity) && canHit.test(entity));
		for (Entity entity : entities) {
			MovingObjectPosition hit = entity.getEntityBoundingBox().expand(margin, margin, margin).calculateIntercept(start, end);
			if (hit != null && start.squareDistanceTo(hit.hitVec) < nearest) {
				nearest = start.squareDistanceTo(hit.hitVec);
				target = new MovingObjectPosition(entity, hit.hitVec);
			}
		}
		return target;
	}

	/** Where it may be in this tick, and what is around that. */
	private static AxisAlignedBB way(final Entity projectile) {
		return projectile.getEntityBoundingBox().addCoord(projectile.motionX, projectile.motionY, projectile.motionZ).expand(NEAR, NEAR, NEAR);
	}

	/** Whether {@code entity} is something that projectiles, and spears, can hit at all. */
	public static boolean canBeHit(final Entity entity) {
		return entity.canBeCollidedWith() && !entity.noClip && !entity.isDead
				&& !(entity instanceof EntityPlayer && ((EntityPlayer) entity).isSpectator());
	}

	/** Whether {@code projectile} is no longer near {@code owner}, or who rides with them, and so hits them from now on. */
	public static boolean isAwayFrom(final Entity projectile, final Entity owner) {
		if (owner == null) {
			return true;
		}
		AxisAlignedBB near = way(projectile);
		for (Entity entity = lowest(owner); entity != null; entity = entity.riddenByEntity) {
			if (near.intersectsWith(entity.getEntityBoundingBox())) {
				return false;
			}
		}
		return true;
	}

	/** Whether the two ride the same, or one the other, or are the same. */
	public static boolean rideTogether(final Entity one, final Entity other) {
		return lowest(one) == lowest(other);
	}

	/** Whom {@code entity} rides, and whom that one rides. */
	private static Entity lowest(final Entity entity) {
		Entity lowest = entity;
		while (lowest.ridingEntity != null) {
			lowest = lowest.ridingEntity;
		}
		return lowest;
	}
}
