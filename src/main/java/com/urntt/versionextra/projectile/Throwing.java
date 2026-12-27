package com.urntt.versionextra.projectile;

import com.urntt.versionextra.mixin.projectile.ConnectionAccessor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

/**
 * How players throw what is new ({@code Projectile.shootFromRotation}). Unlike what 1.8.9 lets them throw, it takes the
 * player's own movement along.
 */
public final class Throwing {
	/** How far it misses for each unit of inaccuracy. */
	private static final double DEVIATION = 0.0172275;

	private Throwing() {
	}

	/** Gives {@code projectile} the motion of a throw to where {@code player} looks, on the server. */
	public static void launch(final Entity projectile, final EntityPlayer player, final float speed) {
		float yaw = (float) Math.toRadians(player.rotationYaw);
		float pitch = (float) Math.toRadians(player.rotationPitch);
		aim(projectile, new Vec3(-MathHelper.sin(yaw) * MathHelper.cos(pitch), -MathHelper.sin(pitch), MathHelper.cos(yaw) * MathHelper.cos(pitch)), speed);
		Vec3 movement = movement(player);
		projectile.motionX += movement.xCoord;
		projectile.motionY += player.onGround ? 0.0 : movement.yCoord;
		projectile.motionZ += movement.zCoord;
	}

	/** Lets {@code projectile} fly in the {@code direction}, or almost, and look there. */
	public static void aim(final Entity projectile, final Vec3 direction, final float speed) {
		Vec3 way = direction.normalize();
		projectile.motionX = (way.xCoord + deviation(projectile)) * speed;
		projectile.motionY = (way.yCoord + deviation(projectile)) * speed;
		projectile.motionZ = (way.zCoord + deviation(projectile)) * speed;
		double horizontal = Math.sqrt(projectile.motionX * projectile.motionX + projectile.motionZ * projectile.motionZ);
		projectile.prevRotationYaw = projectile.rotationYaw = (float) Math.toDegrees(MathHelper.atan2(projectile.motionX, projectile.motionZ));
		projectile.prevRotationPitch = projectile.rotationPitch = (float) Math.toDegrees(MathHelper.atan2(projectile.motionY, horizontal));
	}

	private static double deviation(final Entity projectile) {
		return DEVIATION * (projectile.worldObj.rand.nextDouble() - projectile.worldObj.rand.nextDouble());
	}

	/** How {@code player} moved last, as far as their client told. */
	private static Vec3 movement(final EntityPlayer player) {
		NetHandlerPlayServer connection = ((EntityPlayerMP) player).playerNetServerHandler;
		if (connection == null) {
			return new Vec3(0.0, 0.0, 0.0);
		}
		ConnectionAccessor before = (ConnectionAccessor) connection;
		return player.getPositionVector().subtract(before.versionextra$lastX(), before.versionextra$lastY(), before.versionextra$lastZ());
	}
}
