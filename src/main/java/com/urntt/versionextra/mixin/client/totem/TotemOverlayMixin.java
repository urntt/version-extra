package com.urntt.versionextra.mixin.client.totem;

import com.urntt.versionextra.client.totem.TotemAnimation;
import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shows the totem that saved the player in front of everything in the world. */
@Mixin(EntityRenderer.class)
public abstract class TotemOverlayMixin {
	@Inject(method = "renderHand", at = @At("RETURN"))
	private void versionextra$drawTotem(final float partialTicks, final int eye, final CallbackInfo ci) {
		TotemAnimation.draw(partialTicks);
	}
}
