package com.urntt.versionextra.client.glide;

import com.urntt.versionextra.glide.GlideState;
import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.glide.GlidingPlayer;
import com.urntt.versionextra.mixin.entity.EntityAccessor;
import com.urntt.versionextra.trident.SpinAttack;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** How the body of a gliding player lies in the air ({@code AvatarRenderer.setupRotations} and {@code HumanoidModel.setupAnim}). */
@SideOnly(Side.CLIENT)
public final class GlidingLooks {
	/** The body lies down within this many ticks. */
	private static final float LYING_TICKS = 10.0F;
	private static final float LYING = -90.0F;
	private static final double STILL = 1.0E-5F;
	private static final float HEAD_PITCH = (float) (-Math.PI / 4.0);
	private static final float CALM_SPEED = 0.2F;
	private static final int SNEAKING_FLAG = 1;

	/** A player in the air who holds the sneak key while they are drawn, or {@code null}. */
	private static AbstractClientPlayer sneaking;

	private GlidingLooks() {
	}

	/** Called before {@code player} is drawn. Vanilla bends whoever sneaks, but nobody bends in the air. */
	public static void start(final AbstractClientPlayer player) {
		if ((Gliding.isGliding(player) || SpinAttack.isActive(player)) && player.isSneaking()) {
			sneaking = player;
			setSneaking(player, false);
		}
	}

	/** Called once a player is drawn. */
	public static void end() {
		if (sneaking != null) {
			setSneaking(sneaking, true);
			sneaking = null;
		}
	}

	private static void setSneaking(final AbstractClientPlayer player, final boolean isSneaking) {
		if (player instanceof EntityPlayerSP) {
			((EntityPlayerSP) player).movementInput.sneak = isSneaking;
		} else {
			((EntityAccessor) player).versionextra$setFlag(SNEAKING_FLAG, isSneaking);
		}
	}

	/** Lays the body down, in the frame of a standing player who looks south. */
	public static void lay(final EntityPlayer player, final float partialTicks) {
		if (!Gliding.isGliding(player)) {
			return;
		}
		GlideState state = ((GlidingPlayer) player).versionextra$glide();
		float part = Math.min((state.ticks() + partialTicks) / LYING_TICKS, 1.0F);
		float pitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * partialTicks;
		GlStateManager.rotate(part * part * (LYING - pitch), 1.0F, 0.0F, 0.0F);
		GlStateManager.rotate((float) Math.toDegrees(lean(state.movement(partialTicks), player.getLook(partialTicks))), 0.0F, 1.0F, 0.0F);
	}

	/** How far the body leans to the side in a turn, in radians. */
	static double lean(final Vec3 movement, final Vec3 look) {
		double speed = movement.xCoord * movement.xCoord + movement.zCoord * movement.zCoord;
		double ahead = look.xCoord * look.xCoord + look.zCoord * look.zCoord;
		if (speed <= STILL || ahead <= STILL) {
			return 0.0;
		}
		double along = (movement.xCoord * look.xCoord + movement.zCoord * look.zCoord) / Math.sqrt(speed * ahead);
		return Math.signum(movement.xCoord * look.zCoord - movement.zCoord * look.xCoord) * Math.acos(Math.min(1.0, Math.abs(along)));
	}

	/** Poses the head, arms, and legs of a player's model, or of their armor's, before anything but walking has moved them. */
	public static void pose(final ModelBiped model, final Entity entity) {
		if (!Gliding.isGliding(entity)) {
			return;
		}
		model.bipedHead.rotateAngleX = HEAD_PITCH;
		Vec3 movement = ((GlidingPlayer) entity).versionextra$glide().movement(1.0F);
		float speed = (float) movement.dotProduct(movement) / CALM_SPEED;
		float calm = Math.max(speed * speed * speed, 1.0F);
		for (ModelRenderer limb : new ModelRenderer[] {model.bipedRightArm, model.bipedLeftArm, model.bipedRightLeg, model.bipedLeftLeg}) {
			limb.rotateAngleX /= calm;
		}
	}
}
