package com.urntt.versionextra.client.crossbow;

import com.urntt.versionextra.client.item.FrameTime;
import com.urntt.versionextra.client.translated.OriginalItems;
import com.urntt.versionextra.crossbow.ItemCrossbow;
import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.trident.ItemTrident;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;

/** How players load a crossbow and hold a loaded one ({@code AnimationUtils} and {@code HumanoidModel.setupAnim}). */
public final class CrossbowArms {
	private static final float LEVEL = (float) (-Math.PI / 2.0);

	private CrossbowArms() {
	}

	/** Called once the arms hang and before they swing. */
	public static void pose(final ModelBiped model, final Entity entity) {
		if (!(entity instanceof EntityPlayer)) {
			return;
		}
		EntityPlayer player = (EntityPlayer) entity;
		boolean isMainLeft = Hands.get().isLeftHanded(player);
		ItemStack main = OriginalItems.shown(player.inventory.getCurrentItem());
		ItemStack offhand = Hands.get().offhand(player);
		if (player.getItemInUseCount() <= 0) {
			if (isHeldUp(player, main)) {
				holdUp(model, isMainLeft);
			} else if (isHeldUp(player, offhand)) {
				holdUp(model, !isMainLeft);
			}
			return;
		}
		ItemStack used = OriginalItems.shown(player.getItemInUse());
		boolean usesLeft = Hands.get().usesLeft(player);
		if (isHeldUp(player, used)) {
			holdUp(model, usesLeft);
		} else if (ItemCrossbow.isCrossbow(used)) {
			float ticks = used.getMaxItemUseDuration() - player.getItemInUseCount() + FrameTime.partialTicks();
			float all = ItemCrossbow.loadingTicks(used);
			load(model, usesLeft, Math.min(ticks, all) / all);
		} else if (used.getItemUseAction() != EnumAction.BOW && !ItemTrident.isTrident(used)
				&& isHeldUp(player, Hands.get().usesOffhand(player) ? main : offhand)) {
			holdUp(model, !usesLeft);
		}
	}

	private static boolean isHeldUp(final EntityPlayer player, final ItemStack stack) {
		return !player.isSwingInProgress && ItemCrossbow.isLoaded(stack);
	}

	private static void holdUp(final ModelBiped model, final boolean isLeft) {
		ModelRenderer head = model.bipedHead;
		ModelRenderer holding = arm(model, isLeft);
		ModelRenderer other = arm(model, !isLeft);
		holding.rotateAngleY = (isLeft ? 0.3F : -0.3F) + head.rotateAngleY;
		other.rotateAngleY = (isLeft ? -0.6F : 0.6F) + head.rotateAngleY;
		holding.rotateAngleX = LEVEL + head.rotateAngleX + 0.1F;
		other.rotateAngleX = -1.5F + head.rotateAngleX;
	}

	private static void load(final ModelBiped model, final boolean isLeft, final float progress) {
		ModelRenderer holding = arm(model, isLeft);
		ModelRenderer pulling = arm(model, !isLeft);
		holding.rotateAngleY = isLeft ? 0.8F : -0.8F;
		holding.rotateAngleX = -0.97079635F;
		pulling.rotateAngleY = (0.4F + 0.45F * progress) * (isLeft ? -1.0F : 1.0F);
		pulling.rotateAngleX = holding.rotateAngleX + (LEVEL - holding.rotateAngleX) * progress;
	}

	private static ModelRenderer arm(final ModelBiped model, final boolean isLeft) {
		return isLeft ? model.bipedLeftArm : model.bipedRightArm;
	}
}
