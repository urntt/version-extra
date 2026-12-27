package com.urntt.versionextra.spear;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.Vec3;

/** How far something moved in its last tick, on the server ({@code Entity.getKnownSpeed}). */
public final class KnownMotion {
	private static final Vec3 NONE = new Vec3(0.0, 0.0, 0.0);

	/** What the mod keeps for the connection of each player. */
	public interface Holder {
		/** How far the client said last that the player moved. */
		Vec3 versionextra$motion();
	}

	private KnownMotion() {
	}

	/** Whoever rides moves as what they ride. */
	public static Vec3 of(final Entity entity) {
		Entity moving = entity;
		while (moving.ridingEntity != null) {
			moving = moving.ridingEntity;
		}
		if (moving instanceof EntityPlayer) {
			boolean isKnown = moving instanceof EntityPlayerMP && ((EntityPlayerMP) moving).playerNetServerHandler != null;
			return isKnown ? ((Holder) ((EntityPlayerMP) moving).playerNetServerHandler).versionextra$motion() : NONE;
		}
		return new Vec3(moving.posX - moving.lastTickPosX, moving.posY - moving.lastTickPosY, moving.posZ - moving.lastTickPosZ);
	}
}
