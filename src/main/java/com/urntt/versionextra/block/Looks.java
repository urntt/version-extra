package com.urntt.versionextra.block;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;

/** Where someone looks, for blocks that turn to who places them. */
public final class Looks {
	private Looks() {
	}

	/** The side of a block that {@code placer} looks to the most, up and down included. */
	public static EnumFacing nearest(final EntityLivingBase placer) {
		double pitch = Math.toRadians(placer.rotationPitch);
		double yaw = Math.toRadians(placer.rotationYaw);
		double across = Math.cos(pitch);
		return EnumFacing.getFacingFromVector((float) (-Math.sin(yaw) * across), (float) -Math.sin(pitch), (float) (Math.cos(yaw) * across));
	}
}
