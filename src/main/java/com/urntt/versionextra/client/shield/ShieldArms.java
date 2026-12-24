package com.urntt.versionextra.client.shield;

import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.shield.ShieldBlocking;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

/** How players hold a shield up ({@code HumanoidModel.poseBlockingArm}). */
public final class ShieldArms {
	/** 1.8.9's number of an arm that holds nothing. */
	private static final int NOTHING = 0;
	private static final float RAISED = 0.9424779F;
	private static final float SIDEWAYS = (float) (Math.PI / 6.0);
	/** How far the shield follows the head up, down, and to the sides. */
	private static final float MOST_UP = (float) (-Math.PI * 4.0 / 9.0);
	private static final float MOST_DOWN = 0.43633232F;
	private static final float MOST_SIDEWAYS = (float) (Math.PI / 6.0);

	private ShieldArms() {
	}

	/** Keeps the arm with the shield from the pose that 1.8.9 has for blocking with a sword. */
	public static void start(final ModelBiped model, final Entity entity) {
		if (!isBlocking(entity)) {
			return;
		}
		if (Hands.get().usesLeft((EntityPlayer) entity)) {
			model.heldItemLeft = NOTHING;
		} else {
			model.heldItemRight = NOTHING;
		}
	}

	/** Called once the arms hang and before they swing. */
	public static void pose(final ModelBiped model, final Entity entity) {
		if (!isBlocking(entity)) {
			return;
		}
		boolean isLeft = Hands.get().usesLeft((EntityPlayer) entity);
		ModelRenderer arm = isLeft ? model.bipedLeftArm : model.bipedRightArm;
		ModelRenderer head = model.bipedHead;
		arm.rotateAngleX = arm.rotateAngleX * 0.5F - RAISED + MathHelper.clamp_float(head.rotateAngleX, MOST_UP, MOST_DOWN);
		arm.rotateAngleY = (isLeft ? SIDEWAYS : -SIDEWAYS) + MathHelper.clamp_float(head.rotateAngleY, -MOST_SIDEWAYS, MOST_SIDEWAYS);
	}

	private static boolean isBlocking(final Entity entity) {
		return entity instanceof EntityPlayer && ((EntityPlayer) entity).getItemInUseCount() > 0
				&& ShieldBlocking.isShield(((EntityPlayer) entity).getItemInUse());
	}
}
