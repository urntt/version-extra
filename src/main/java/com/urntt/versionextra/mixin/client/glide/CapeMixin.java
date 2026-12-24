package com.urntt.versionextra.mixin.client.glide;

import com.urntt.versionextra.client.glide.WingsLayer;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.layers.LayerCape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides the cape of players with wings, which show it instead. */
@Mixin(LayerCape.class)
public abstract class CapeMixin {
	@Inject(method = "doRenderLayer(Lnet/minecraft/client/entity/AbstractClientPlayer;FFFFFFF)V", at = @At("HEAD"), cancellable = true)
	private void versionextra$hideBehindWings(final AbstractClientPlayer player, final float limbSwing, final float limbSwingAmount,
			final float partialTicks, final float age, final float headYaw, final float headPitch, final float scale, final CallbackInfo ci) {
		if (WingsLayer.isWorn(player)) {
			ci.cancel();
		}
	}
}
