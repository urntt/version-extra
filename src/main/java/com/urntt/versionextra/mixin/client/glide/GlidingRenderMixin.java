package com.urntt.versionextra.mixin.client.glide;

import com.urntt.versionextra.client.glide.GlidingLooks;
import com.urntt.versionextra.client.trident.SpinLayer;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lays players down who glide or whom a trident throws. */
@Mixin(RenderPlayer.class)
public abstract class GlidingRenderMixin {
	private static final String DO_RENDER = "doRender(Lnet/minecraft/client/entity/AbstractClientPlayer;DDDFF)V";

	@Inject(method = DO_RENDER, at = @At("HEAD"))
	private void versionextra$startGlider(final AbstractClientPlayer player, final double x, final double y, final double z,
			final float yaw, final float partialTicks, final CallbackInfo ci) {
		GlidingLooks.start(player);
	}

	@Inject(method = DO_RENDER, at = @At("RETURN"))
	private void versionextra$endGlider(final AbstractClientPlayer player, final double x, final double y, final double z,
			final float yaw, final float partialTicks, final CallbackInfo ci) {
		GlidingLooks.end();
	}

	@Inject(method = "rotateCorpse(Lnet/minecraft/client/entity/AbstractClientPlayer;FFF)V", at = @At("RETURN"))
	private void versionextra$layGlider(final AbstractClientPlayer player, final float age, final float yaw, final float partialTicks,
			final CallbackInfo ci) {
		if (!player.isPlayerSleeping() && player.isEntityAlive()) {
			SpinLayer.lay(player, age, partialTicks);
		}
		GlidingLooks.lay(player, partialTicks);
	}
}
