package com.urntt.versionextra.client.trident;

import com.urntt.versionextra.client.Pose;
import com.urntt.versionextra.client.item.DrawnItem;
import com.urntt.versionextra.client.item.FrameTime;
import com.urntt.versionextra.client.item.NewerPlaces;
import com.urntt.versionextra.client.translated.OriginalItems;
import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.trident.ItemTrident;
import com.urntt.versionextra.trident.SpinAttack;
import javax.vecmath.Matrix4f;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

/** How players hold and raise tridents ({@code items/trident.json}, {@code FirstPersonHandsAndItemsRenderer}, and {@code HumanoidModel}). */
public final class TridentLooks {
	/** How high the shape is in its file, whose numbers could not go low enough otherwise. */
	private static final float RAISED_SHAPE = 1.0F;
	private static final Matrix4f FIRST_PERSON = place(0.0F, -90.0F, 25.0F, -3.0F, 17.0F, 1.0F);
	private static final Matrix4f FIRST_PERSON_LEFT = place(0.0F, 90.0F, -25.0F, 13.0F, 17.0F, 1.0F);
	private static final Matrix4f THIRD_PERSON = NewerPlaces.inHand(place(0.0F, 60.0F, 0.0F, 11.0F, 17.0F, -2.0F));
	private static final Matrix4f THIRD_PERSON_LEFT = NewerPlaces.inHand(place(0.0F, 60.0F, 0.0F, 3.0F, 17.0F, 12.0F));
	private static final Matrix4f THROWING = NewerPlaces.inHand(place(0.0F, 90.0F, 180.0F, 8.0F, -17.0F, 9.0F));
	private static final Matrix4f THROWING_LEFT = NewerPlaces.inHand(place(0.0F, 90.0F, 180.0F, 8.0F, -17.0F, -7.0F));
	private static final float DRAWING_TICKS = 10.0F;
	private static final float SHAKING_POWER = 0.1F;
	private static final float SHAKING_SPEED = 1.3F;
	private static final float SHAKING = 0.004F;
	/** How far 1.8.9 raises an arm that holds something, for which the newer game has another place here. */
	private static final float HOLDING = (float) (Math.PI / 10.0);

	private TridentLooks() {
	}

	private static Matrix4f place(final float rotationX, final float rotationY, final float rotationZ, final float x, final float y,
			final float z) {
		return new Pose().multiply(NewerPlaces.display(rotationX, rotationY, rotationZ, x, y, z, 1.0F))
				.translate(0.0F, -RAISED_SHAPE, 0.0F).matrix();
	}

	/** Where the trident that is being drawn is, or {@code null} where it is a flat picture. */
	public static Matrix4f place(final TransformType view) {
		boolean isLeft = Hands.get().drawsLeft();
		EntityPlayer player = DrawnItem.holder() instanceof EntityPlayer ? (EntityPlayer) DrawnItem.holder() : null;
		int remainingTicks = player == null ? 0 : Hands.get().drawnUseCount(player);
		if (view == TransformType.THIRD_PERSON) {
			return remainingTicks > 0 ? isLeft ? THROWING_LEFT : THROWING : isLeft ? THIRD_PERSON_LEFT : THIRD_PERSON;
		}
		if (view != TransformType.FIRST_PERSON) {
			return null;
		}
		Pose hand = new Pose();
		if (remainingTicks > 0) {
			hand = raised(DrawnItem.stack().getMaxItemUseDuration() - (remainingTicks - FrameTime.partialTicks() + 1.0F));
		} else if (SpinAttack.isActive(player)) {
			hand.translate(-0.4F, 0.8F, 0.3F).rotateY(65.0F).rotateZ(-85.0F);
		}
		return NewerPlaces.own(hand.multiply(isLeft ? FIRST_PERSON_LEFT : FIRST_PERSON).matrix());
	}

	/** Once it has been held up for {@code held} ticks. */
	private static Pose raised(final float held) {
		float power = Math.min(held / DRAWING_TICKS, 1.0F);
		Pose pose = new Pose().translate(-0.5F, 0.7F, 0.1F).rotateX(-55.0F).rotateY(35.3F).rotateZ(-9.785F);
		if (power > SHAKING_POWER) {
			pose.translate(0.0F, MathHelper.sin((held - SHAKING_POWER) * SHAKING_SPEED) * (power - SHAKING_POWER) * SHAKING, 0.0F);
		}
		return pose.translate(0.0F, 0.0F, power * 0.2F).scale(1.0F, 1.0F, 1.0F + power * 0.2F).rotateY(-45.0F);
	}

	/** Raises the arm that is about to throw one. Called once the arms hang and before they swing. */
	public static void pose(final ModelBiped model, final Entity entity) {
		if (!(entity instanceof EntityPlayer) || ((EntityPlayer) entity).getItemInUseCount() <= 0) {
			return;
		}
		EntityPlayer player = (EntityPlayer) entity;
		ItemStack used = OriginalItems.shown(player.getItemInUse());
		if (!ItemTrident.isTrident(used)) {
			return;
		}
		boolean isLeft = Hands.get().usesLeft(player);
		ModelRenderer arm = isLeft ? model.bipedLeftArm : model.bipedRightArm;
		float walking = (isLeft ? model.heldItemLeft : model.heldItemRight) == 0 ? arm.rotateAngleX / 2.0F : arm.rotateAngleX + HOLDING;
		arm.rotateAngleX = walking - (float) Math.PI;
		arm.rotateAngleY = 0.0F;
	}
}
