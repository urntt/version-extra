package com.urntt.versionextra.mixin.client.spyglass;

import com.urntt.versionextra.client.spyglass.Scope;
import net.minecraft.client.renderer.ItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nobody sees their own hands through a spyglass. Forge's event for it would also leave out fire and water. */
@Mixin(ItemRenderer.class)
public abstract class ScopedHandMixin {
	@Inject(method = "renderItemInFirstPerson", at = @At("HEAD"), cancellable = true)
	private void versionextra$hideHands(final float partialTicks, final CallbackInfo info) {
		if (Scope.isInView()) {
			info.cancel();
		}
	}
}
