package com.urntt.versionextra.spear;

import com.urntt.versionextra.projectile.Flight;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Whom a spear touches: everyone in the line from its near to its far end ({@code ProjectileUtil.getHitEntitiesAlong}). */
final class Reach {
	/** From the eyes, in blocks. Nobody can be hit who is nearer. */
	private static final double NEAR = 2.0;
	private static final double FAR = 4.5;
	private static final double FAR_IN_CREATIVE = 6.5;
	/** How far from the line someone can be. */
	private static final double MARGIN = 0.125;
	private static final double AROUND = 1.0;

	private Reach() {
	}

	/** Where {@code player} looks. 1.8.9 turns their head a tick later on the server. */
	static Vec3 look(final EntityPlayer player) {
		float yaw = (float) Math.toRadians(player.rotationYaw);
		float pitch = (float) Math.toRadians(player.rotationPitch);
		return new Vec3(-MathHelper.sin(yaw) * MathHelper.cos(pitch), -MathHelper.sin(pitch), MathHelper.cos(yaw) * MathHelper.cos(pitch));
	}

	/** Everyone and everything that the spear of {@code player} touches now. It reaches further ahead the faster they move. */
	static List<Entity> touched(final EntityPlayer player) {
		World world = player.worldObj;
		Vec3 look = look(player);
		Vec3 eyes = new Vec3(player.posX, player.posY + player.getEyeHeight(), player.posZ);
		Vec3 start = along(eyes, look, NEAR);
		Vec3 end = along(eyes, look, (player.capabilities.isCreativeMode ? FAR_IN_CREATIVE : FAR)
				+ Math.max(0.0, KnownMotion.of(player).dotProduct(look)));
		MovingObjectPosition block = trace(world, eyes, end);
		if (block != null) {
			end = block.hitVec;
			if (eyes.squareDistanceTo(end) < eyes.squareDistanceTo(start)) {
				return Collections.emptyList();
			}
		}
		double around = MARGIN / 2.0 + AROUND;
		AxisAlignedBB area = new AxisAlignedBB(start.xCoord, start.yCoord, start.zCoord, end.xCoord, end.yCoord, end.zCoord)
				.expand(around, around, around);
		List<Entity> touched = new ArrayList<>();
		for (Entity entity : world.getEntitiesInAABBexcluding(player, area, entity -> canHit(player, entity))) {
			if (touches(world, start, end, entity.getEntityBoundingBox())) {
				touched.add(entity);
			}
		}
		return touched;
	}

	private static Vec3 along(final Vec3 eyes, final Vec3 look, final double distance) {
		return eyes.addVector(look.xCoord * distance, look.yCoord * distance, look.zCoord * distance);
	}

	private static MovingObjectPosition trace(final World world, final Vec3 from, final Vec3 to) {
		return world.rayTraceBlocks(from, to, false, true, false);
	}

	private static boolean canHit(final EntityPlayer player, final Entity target) {
		return Flight.canBeHit(target) && target.isEntityAlive() && !Flight.rideTogether(player, target)
				&& !(target instanceof EntityPlayer && !player.canAttackPlayer((EntityPlayer) target));
	}

	private static boolean touches(final World world, final Vec3 start, final Vec3 end, final AxisAlignedBB box) {
		if (box.isVecInside(start) || box.calculateIntercept(start, end) != null) {
			return true;
		}
		AxisAlignedBB wider = box.expand(MARGIN, MARGIN, MARGIN);
		MovingObjectPosition beside = wider.isVecInside(start) ? null : wider.calculateIntercept(start, end);
		if (beside == null) {
			return false;
		}
		// Nothing may be between the line and the one next to it.
		Vec3 middle = new Vec3((box.minX + box.maxX) / 2.0, (box.minY + box.maxY) / 2.0, (box.minZ + box.maxZ) / 2.0);
		MovingObjectPosition block = trace(world, beside.hitVec, middle);
		return box.calculateIntercept(beside.hitVec, block == null ? middle : block.hitVec) != null;
	}
}
