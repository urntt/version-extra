package com.urntt.versionextra.client.spear;

import com.urntt.versionextra.client.translated.OriginalItems;
import com.urntt.versionextra.crossbow.ItemCrossbow;
import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.spear.ItemSpear;
import com.urntt.versionextra.spear.Stabbing;
import com.urntt.versionextra.trident.ItemTrident;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

/** The arms of players who hold a spear ({@code SpearAnimations.thirdPersonHandUse} and {@code thirdPersonAttackHand}). */
public final class SpearArms {
	private static final float PI = (float) Math.PI;
	private static final float RAISED = 0.8F - PI / 2.0F;
	private static final float GLIDING = 0.9599311F;
	private static final float OUTWARDS = 0.1F;
	private static final float MOST_TURN = (float) Math.toRadians(60.0);
	private static final float HIGHEST = (float) Math.toRadians(-120.0);
	private static final float LOWEST = (float) Math.toRadians(30.0);

	private SpearArms() {
	}

	/**
	 * Called once the arms hang and before they swing.
	 *
	 * @param age that of the entity in this frame, or 0 for an arm in first person
	 */
	public static void pose(final ModelBiped model, final Entity entity, final float age) {
		if (!(entity instanceof EntityPlayer)) {
			return;
		}
		EntityPlayer player = (EntityPlayer) entity;
		boolean isMainLeft = Hands.get().isLeftHanded(player);
		ItemStack main = OriginalItems.shown(player.inventory.getCurrentItem());
		ItemStack offhand = Hands.get().offhand(player);
		boolean usesOffhand = player.getItemInUseCount() > 0 && Hands.get().usesOffhand(player);
		boolean usesMain = player.getItemInUseCount() > 0 && !usesOffhand;
		float partialTicks = age - entity.ticksExisted;
		if (ItemSpear.isSpear(main) && !takesBothArms(player, offhand, usesOffhand)) {
			hold(model, player, main, isMainLeft, usesMain, partialTicks);
		}
		if (ItemSpear.isSpear(offhand) && !takesBothArms(player, main, usesMain)) {
			hold(model, player, offhand, !isMainLeft, usesOffhand, partialTicks);
		}
		if (Stabbing.isBy(player)) {
			if (model.swingProgress > 0.0F && !Hands.get().swingsLeft(player)) {
				stabRight(model, model.swingProgress);
			} else if (partialTicks >= 0.0F && Hands.get().swingsLeft(player) && player.getSwingProgress(partialTicks) > 0.0F) {
				stabLeft(model, player.getSwingProgress(partialTicks));
			}
		}
	}

	/** Whether {@code other}, which is in the other hand, moves the arm with the spear, too. */
	private static boolean takesBothArms(final EntityPlayer player, final ItemStack other, final boolean isUsed) {
		return ItemCrossbow.isLoaded(other) && !player.isSwingInProgress
				|| isUsed && (ItemCrossbow.isCrossbow(other) || ItemTrident.isTrident(other) || other.getItemUseAction() == EnumAction.BOW);
	}

	private static void hold(final ModelBiped model, final EntityPlayer player, final ItemStack spear, final boolean isLeft,
			final boolean isUsed, final float partialTicks) {
		ModelRenderer arm = isLeft ? model.bipedLeftArm : model.bipedRightArm;
		float side = isLeft ? -1.0F : 1.0F;
		float turn = model.bipedHead.rotateAngleY - OUTWARDS * side;
		float raise = model.bipedHead.rotateAngleX + RAISED - (Gliding.isGliding(player) ? GLIDING : 0.0F);
		arm.rotateAngleY = MathHelper.clamp_float(turn, -MOST_TURN, MOST_TURN);
		arm.rotateAngleX = MathHelper.clamp_float(raise, HIGHEST, LOWEST);
		if (!isUsed) {
			return;
		}
		HeldOut out = new HeldOut(ItemSpear.kind(spear), spear.getMaxItemUseDuration() - player.getItemInUseCount() + partialTicks);
		arm.rotateAngleY -= side * (float) Math.toRadians(out.fastSway * out.sway);
		arm.rotateAngleZ -= side * (float) Math.toRadians(out.slowSway * out.sway * 0.5F);
		arm.rotateAngleX += (float) Math.toRadians(-40.0F * out.raisedFirst + 30.0F * out.raisedNext - 20.0F * out.raisedLast
				+ 20.0F * out.sunk + 10.0F * out.ended + 0.6F * out.slowSway * out.sway);
	}

	/** How a stab moves the arm. */
	private static float stab(final float swing) {
		float start = Easing.inOutSine(Easing.progress(swing, 0.0F, 0.05F));
		return (float) Math.toRadians(90.0F * start - 120.0F * SpearLooks.ahead(swing) + 30.0F * SpearLooks.back(swing));
	}

	/** How a swing turns the body, to the right. */
	private static float turn(final float swing) {
		return MathHelper.sin(MathHelper.sqrt_float(swing) * PI * 2.0F) * 0.2F;
	}

	/** How far a swing lowers the arm. */
	private static float lower(final ModelBiped model, final float swing) {
		float rest = (1.0F - swing) * (1.0F - swing);
		return MathHelper.sin((1.0F - rest * rest) * PI) * 1.2F
				+ MathHelper.sin(swing * PI) * -(model.bipedHead.rotateAngleX - 0.7F) * 0.75F;
	}

	/** Takes back what 1.8.9 is about to do with both arms for a swing of the right one. */
	private static void stabRight(final ModelBiped model, final float swing) {
		float turn = turn(swing);
		model.bipedRightArm.rotateAngleX += lower(model, swing) + stab(swing);
		model.bipedRightArm.rotateAngleY -= turn * 3.0F;
		model.bipedRightArm.rotateAngleZ += MathHelper.sin(swing * PI) * 0.4F;
		model.bipedLeftArm.rotateAngleX -= turn;
		model.bipedLeftArm.rotateAngleY -= turn;
	}

	/** Takes back what urntt/version-forge is about to do with both arms for a swing of the left one. */
	private static void stabLeft(final ModelBiped model, final float swing) {
		float turn = -turn(swing);
		model.bipedLeftArm.rotateAngleX += lower(model, swing) - turn + stab(swing);
		model.bipedLeftArm.rotateAngleY -= turn * 3.0F;
		model.bipedLeftArm.rotateAngleZ += MathHelper.sin(swing * PI) * 0.4F;
		model.bipedRightArm.rotateAngleY -= turn;
	}
}
