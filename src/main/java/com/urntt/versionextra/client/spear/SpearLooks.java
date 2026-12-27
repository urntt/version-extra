package com.urntt.versionextra.client.spear;

import com.urntt.versionextra.client.Pose;
import com.urntt.versionextra.client.item.DrawnItem;
import com.urntt.versionextra.client.item.FrameTime;
import com.urntt.versionextra.client.item.NewerPlaces;
import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.spear.ItemSpear;
import com.urntt.versionextra.spear.Stabbing;
import javax.vecmath.Matrix4f;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;


/**
 * How players hold a spear, stab with it, and hold it out ({@code spear_in_hand.json} and {@code SpearAnimations}). Left hands are
 * drawn into a mirrored view, so what the newer game turns the other way for them is the same here.
 */
public final class SpearLooks {
	/** How much further than other items it goes down while its holder takes it. */
	private static final float SWAP_SCALE = 1.95F;
	/** How far a stab goes ahead, seen from outside. */
	private static final float AHEAD = 0.38F;
	private static final Matrix4f FIRST_PERSON = display(-20.0F, 90.0F, -35.0F, 3.13F, 2.0F, 0.13F, 1.36F);
	private static final Matrix4f FIRST_PERSON_LEFT = display(-20.0F, -90.0F, 35.0F, 3.13F, 2.0F, 0.13F, 1.36F);
	private static final Matrix4f THIRD_PERSON = display(5.0F, 270.0F, -40.0F, 0.0F, 2.0F, 2.0F, 1.7F);
	private static final Matrix4f THIRD_PERSON_LEFT = display(5.0F, -270.0F, 40.0F, 0.0F, 2.0F, 2.0F, 1.7F);

	private SpearLooks() {
	}

	/** It is half as thick as other items of its size. */
	private static Matrix4f display(final float rotationX, final float rotationY, final float rotationZ, final float x, final float y,
			final float z, final float scale) {
		return new Pose().multiply(NewerPlaces.display(rotationX, rotationY, rotationZ, x, y, z, scale)).scale(1.0F, 1.0F, 0.5F).matrix();
	}

	/** Whether the spear in the hand of {@code player} that is being drawn does its own movement instead of that of other items. */
	public static boolean isStabbing(final EntityPlayer player, final ItemStack drawn) {
		return ItemSpear.isSpear(drawn) && Stabbing.isBy(player);
	}

	/** How low the hand of {@code player} with {@code drawn} is, that would be {@code lowered} with another item. */
	public static float lowered(final EntityPlayer player, final ItemStack drawn, final float lowered) {
		return !ItemSpear.isSpear(drawn) ? lowered : Hands.get().drawnUseCount(player) > 0 ? 0.0F : lowered * SWAP_SCALE;
	}

	/** Where the spear that is being drawn is, or {@code null} where it is a flat picture. */
	public static Matrix4f place(final TransformType view) {
		if (view != TransformType.FIRST_PERSON && view != TransformType.THIRD_PERSON) {
			return null;
		}
		boolean isLeft = Hands.get().drawsLeft();
		boolean isOwn = view == TransformType.FIRST_PERSON;
		Pose pose = new Pose();
		if (DrawnItem.holder() instanceof EntityPlayer) {
			move(pose, (EntityPlayer) DrawnItem.holder(), isOwn);
		}
		if (isOwn) {
			return NewerPlaces.own(pose.multiply(isLeft ? FIRST_PERSON_LEFT : FIRST_PERSON).matrix());
		}
		return NewerPlaces.inHand(pose.multiply(isLeft ? THIRD_PERSON_LEFT : THIRD_PERSON).matrix());
	}

	private static void move(final Pose pose, final EntityPlayer player, final boolean isOwn) {
		float partialTicks = FrameTime.partialTicks();
		float swing = Stabbing.isBy(player) ? Hands.get().drawnSwing(player, partialTicks) : 0.0F;
		int remainingTicks = Hands.get().drawnUseCount(player);
		if (remainingTicks <= 0) {
			if (isOwn) {
				stab(pose, swing);
			} else if (swing > 0.0F) {
				stabOutside(pose, swing);
			}
			return;
		}
		ItemStack spear = DrawnItem.stack();
		int used = spear.getMaxItemUseDuration() - remainingTicks;
		float jolt = SpearJolts.of(player, partialTicks);
		if (isOwn) {
			holdOut(pose, new HeldOut(ItemSpear.kind(spear), used + partialTicks - 1.0F), jolt);
		} else {
			if (swing > 0.0F) {
				stabOutside(pose, swing);
			}
			if (used + partialTicks > 0.0F) {
				holdOutOutside(pose, new HeldOut(ItemSpear.kind(spear), used + partialTicks), swing, jolt);
			}
		}
	}

	/** {@code firstPersonAttack}. */
	private static void stab(final Pose pose, final float swing) {
		float start = Easing.inOutSine(Easing.progress(swing, 0.0F, 0.05F));
		float middle = Easing.outBack(Easing.progress(swing, 0.05F, 0.2F));
		float end = Easing.inOutExpo(Easing.progress(swing, 0.4F, 1.0F));
		pose.translate(0.1F * (start - middle), -0.075F * (start - end), 0.65F * (start - middle)).rotateX(-70.0F * (start - end))
				.translate(0.0F, 0.0F, -0.25F * (end - middle));
	}

	/** {@code firstPersonUse}. */
	private static void holdOut(final Pose pose, final HeldOut out, final float jolt) {
		pose.translate(out.raised * 0.15F - out.raisedLast * 0.05F - out.swayed * 0.1F + out.slowSway * 0.005F,
				out.raised * -0.075F + out.raisedNext * 0.075F + out.fastSway * 0.01F,
				out.raisedFirst * 0.05F - out.raisedLast * 0.05F + out.slowSway * 0.005F);
		pose.translate(0.0F, 0.1F, 0.0F)
				.rotateX(-65.0F * Easing.inOutBack(out.raised) - 35.0F * out.sunk + 100.0F * out.ended - 0.5F * out.fastSway)
				.translate(0.0F, -0.1F, 0.0F);
		pose.translate(0.15F, 0.0F, 0.0F)
				.rotateY(90.0F * Easing.progress(out.raised, 0.5F, 0.55F) - 90.0F * out.swayed - 2.0F * out.slowSway)
				.translate(-0.15F, 0.0F, 0.0F);
		pose.translate(0.0F, -jolt, 0.0F);
	}

	/** {@code thirdPersonAttackItem}. */
	private static void stabOutside(final Pose pose, final float swing) {
		float out = ahead(swing) - back(swing);
		pose.translate(0.0F, -0.125F, 0.125F).rotateX(-70.0F * out).translate(0.0F, 0.125F, -0.125F).translate(0.0F, AHEAD * out, 0.0F);
	}

	/** {@code thirdPersonUseItem}. */
	private static void holdOutOutside(final Pose pose, final HeldOut out, final float swing, final float jolt) {
		float raised = 1.0F - Easing.outBack(1.0F - out.raised);
		pose.translate(0.0F, -jolt * 0.4F, -AHEAD * (raised - out.ended) + jolt);
		pose.translate(0.0F, -0.03125F, 0.125F)
				.rotateX(-70.0F * (out.raised - out.ended) + 40.0F * (ahead(swing) - back(swing)))
				.translate(0.0F, 0.03125F, -0.125F);
		pose.translate(0.0F, 0.0F, 0.125F).rotateY(90.0F * (out.raised - out.swayed + 3.0F * back(swing) + ahead(swing)))
				.translate(0.0F, 0.0F, -0.125F);
	}

	/** How far a stab is ahead, seen from outside. */
	static float ahead(final float swing) {
		return Easing.inQuad(Easing.progress(swing, 0.05F, 0.2F));
	}

	/** How far a stab went back again. */
	static float back(final float swing) {
		return Easing.inOutExpo(Easing.progress(swing, 0.4F, 1.0F));
	}
}
