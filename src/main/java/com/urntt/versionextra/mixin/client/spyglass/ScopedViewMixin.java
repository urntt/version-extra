package com.urntt.versionextra.mixin.client.spyglass;

import com.urntt.versionextra.client.spyglass.Scope;
import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zooms in, and slows the mouse down, for a player who looks through a spyglass. */
@Mixin(EntityRenderer.class)
public abstract class ScopedViewMixin {
	@Inject(method = "getFOVModifier", at = @At("RETURN"), cancellable = true)
	private void versionextra$zoom(final float partialTicks, final boolean isWorld, final CallbackInfoReturnable<Float> cir) {
		if (isWorld) {
			cir.setReturnValue(Scope.fov(cir.getReturnValue(), partialTicks));
		}
	}

	@ModifyConstant(method = "updateCameraAndRender", constant = @Constant(floatValue = 8.0F))
	private float versionextra$slowMouse(final float speed) {
		return Scope.mouseSpeed(speed);
	}
}
