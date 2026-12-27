package com.urntt.versionextra.mixin.client.bundle;

import com.urntt.versionextra.bundle.ItemBundle;
import com.urntt.versionextra.client.item.FrameTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Swings a bundle that is being emptied. 1.8.9 holds every item still that the player uses. */
@Mixin(ItemRenderer.class)
public abstract class BundleSwingMixin {
	@Shadow
	private ItemStack itemToRender;

	@Shadow
	protected abstract void doItemUsedTransformations(float swingProgress);

	@Unique
	private boolean versionextra$isEmptying() {
		return ItemBundle.isBundle(this.itemToRender) && Minecraft.getMinecraft().thePlayer.getItemInUseCount() > 0;
	}

	@Inject(method = "transformFirstPersonItem", at = @At("HEAD"))
	private void versionextra$moveBundle(final float equipProgress, final float swingProgress, final CallbackInfo info) {
		if (this.versionextra$isEmptying()) {
			this.doItemUsedTransformations(Minecraft.getMinecraft().thePlayer.getSwingProgress(FrameTime.partialTicks()));
		}
	}

	@ModifyVariable(method = "transformFirstPersonItem", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private float versionextra$swingBundle(final float swingProgress) {
		return this.versionextra$isEmptying() ? Minecraft.getMinecraft().thePlayer.getSwingProgress(FrameTime.partialTicks()) : swingProgress;
	}
}
