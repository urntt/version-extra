package com.urntt.versionextra.client.spyglass;

import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.spyglass.ItemSpyglass;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

/** How players hold a spyglass to their eye ({@code HumanoidModel.poseRightArm}). */
public final class SpyglassArms {
	private static final float RAISED = 1.9198622F;
	private static final float INWARDS = (float) (Math.PI / 12.0);
	/** How much further the arm of someone who sneaks is up. */
	private static final float RAISED_SNEAKING = (float) (Math.PI / 12.0);
	private static final float MOST_UP = -2.4F;
	private static final float MOST_DOWN = 3.3F;
	/** How 1.8.9 lets arms sway. */
	private static final float ROLL_SPEED = 0.09F;
	private static final float PITCH_SPEED = 0.067F;
	private static final float SWAY = 0.05F;

	private SpyglassArms() {
	}

	/** Called once the arms hang and before they swing. */
	public static void pose(final ModelBiped model, final Entity entity) {
		if (!isScoping(entity)) {
			return;
		}
		boolean isLeft = Hands.get().usesLeft((EntityPlayer) entity);
		ModelRenderer arm = arm(model, isLeft);
		ModelRenderer head = model.bipedHead;
		arm.rotateAngleX = MathHelper.clamp_float(head.rotateAngleX - RAISED - (model.isSneak ? RAISED_SNEAKING : 0.0F), MOST_UP, MOST_DOWN);
		arm.rotateAngleY = head.rotateAngleY + (isLeft ? INWARDS : -INWARDS);
	}

	/** Called at the end: the arm does not sway. */
	public static void steady(final ModelBiped model, final float age, final Entity entity) {
		if (!isScoping(entity)) {
			return;
		}
		boolean isLeft = Hands.get().usesLeft((EntityPlayer) entity);
		ModelRenderer arm = arm(model, isLeft);
		float roll = MathHelper.cos(age * ROLL_SPEED) * SWAY + SWAY;
		float pitch = MathHelper.sin(age * PITCH_SPEED) * SWAY;
		arm.rotateAngleZ += isLeft ? roll : -roll;
		arm.rotateAngleX += isLeft ? pitch : -pitch;
	}

	private static ModelRenderer arm(final ModelBiped model, final boolean isLeft) {
		return isLeft ? model.bipedLeftArm : model.bipedRightArm;
	}

	private static boolean isScoping(final Entity entity) {
		return entity instanceof EntityPlayer && ItemSpyglass.isScoping((EntityPlayer) entity);
	}
}
