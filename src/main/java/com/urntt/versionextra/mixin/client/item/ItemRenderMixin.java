package com.urntt.versionextra.mixin.client.item;

import com.urntt.versionextra.client.bundle.BundleIcon;
import com.urntt.versionextra.client.item.CooldownOverlay;
import com.urntt.versionextra.client.item.DrawnItem;
import com.urntt.versionextra.client.shield.ShieldModels;
import com.urntt.versionextra.client.spyglass.SpyglassLayer;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws shields, bundles, spyglasses, and cooldowns. */
@Mixin(RenderItem.class)
public abstract class ItemRenderMixin {
	/** 1.8.9 asks an item's model only for a stack, not for who holds it. */
	@Inject(method = "renderItemModelForEntity", at = @At("HEAD"), cancellable = true)
	private void versionextra$startHolder(final ItemStack stack, final EntityLivingBase holder, final TransformType view, final CallbackInfo info) {
		if (SpyglassLayer.hidesInHand(stack, holder, view)) {
			info.cancel();
			return;
		}
		DrawnItem.start(stack, holder);
	}

	@Inject(method = "renderItemModelForEntity", at = @At("RETURN"))
	private void versionextra$endHolder(final ItemStack stack, final EntityLivingBase holder, final TransformType view, final CallbackInfo info) {
		DrawnItem.end();
	}

	@ModifyVariable(method = "renderEffect", at = @At("HEAD"), argsOnly = true)
	private IBakedModel versionextra$glint(final IBakedModel model) {
		return ShieldModels.glint(model);
	}

	@Inject(method = "renderItemIntoGUI", at = @At("HEAD"), cancellable = true)
	private void versionextra$drawOpenBundle(final ItemStack stack, final int x, final int y, final CallbackInfo info) {
		if (BundleIcon.drawOpen((RenderItem) (Object) this, stack, x, y)) {
			info.cancel();
		}
	}

	@Inject(method = "renderItemOverlayIntoGUI", at = @At("RETURN"))
	private void versionextra$drawOverlay(final FontRenderer font, final ItemStack stack, final int x, final int y, final String text,
			final CallbackInfo info) {
		BundleIcon.drawBar(stack, x, y);
		CooldownOverlay.draw(stack, x, y);
	}
}
