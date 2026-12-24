package com.urntt.versionextra.glide;

import net.minecraft.util.Vec3;

/** How far the wings on someone's back are spread, which follows what they do ({@code ElytraAnimationState}). In radians. */
public final class WingAngles {
	private static final float PI = (float) Math.PI;
	private static final float FOLDED_PITCH = PI / 12.0F;
	private static final float FOLDED_ROLL = -PI / 12.0F;
	private static final float SNEAKING_PITCH = PI * 2.0F / 9.0F;
	private static final float SNEAKING_YAW = 0.08726646F;
	private static final float SNEAKING_ROLL = -PI / 4.0F;
	private static final float SPREAD_PITCH = PI / 9.0F;
	private static final float SPREAD_ROLL = -PI / 2.0F;
	/** How much of the way to where they belong the wings move in a tick. */
	private static final float SPEED = 0.3F;
	/** The wings of someone who only stands there, and of everyone who is no player. */
	public static final WingAngles FOLDED = folded();

	private float pitch;
	private float yaw;
	private float roll;
	private float lastPitch;
	private float lastYaw;
	private float lastRoll;

	private static WingAngles folded() {
		WingAngles angles = new WingAngles();
		angles.pitch = FOLDED_PITCH;
		angles.lastPitch = FOLDED_PITCH;
		angles.roll = FOLDED_ROLL;
		angles.lastRoll = FOLDED_ROLL;
		return angles;
	}

	/** @param movement the way a gliding player moves, or {@code null} for one who does not glide */
	void tick(final Vec3 movement, final boolean sneaking) {
		this.lastPitch = this.pitch;
		this.lastYaw = this.yaw;
		this.lastRoll = this.roll;
		if (movement != null) {
			// Someone who falls straight down folds the wings.
			float spread = movement.yCoord < 0.0 ? 1.0F - (float) Math.pow(-movement.normalize().yCoord, 1.5) : 1.0F;
			this.move(FOLDED_PITCH + (SPREAD_PITCH - FOLDED_PITCH) * spread, 0.0F, FOLDED_ROLL + (SPREAD_ROLL - FOLDED_ROLL) * spread);
		} else if (sneaking) {
			this.move(SNEAKING_PITCH, SNEAKING_YAW, SNEAKING_ROLL);
		} else {
			this.move(FOLDED_PITCH, 0.0F, FOLDED_ROLL);
		}
	}

	private void move(final float toPitch, final float toYaw, final float toRoll) {
		this.pitch += (toPitch - this.pitch) * SPEED;
		this.yaw += (toYaw - this.yaw) * SPEED;
		this.roll += (toRoll - this.roll) * SPEED;
	}

	public float pitch(final float partialTicks) {
		return this.lastPitch + (this.pitch - this.lastPitch) * partialTicks;
	}

	public float yaw(final float partialTicks) {
		return this.lastYaw + (this.yaw - this.lastYaw) * partialTicks;
	}

	public float roll(final float partialTicks) {
		return this.lastRoll + (this.roll - this.lastRoll) * partialTicks;
	}
}
