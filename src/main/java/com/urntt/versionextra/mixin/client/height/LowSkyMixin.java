package com.urntt.versionextra.mixin.client.height;

import com.urntt.versionextra.client.height.FogColor;
import com.urntt.versionextra.height.HeightRange;
import com.urntt.versionextra.height.Heights;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.RenderGlobal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.8.9 surrounds a player below the horizon with black, since only the void is left there. In a world that goes on below
 * that, they see the color of the fog there, as in the newer game: it is dark only near the bottom.
 */
@Mixin(RenderGlobal.class)
public abstract class LowSkyMixin {
	@Unique
	private boolean versionextra$isLow;

	/** The game draws the black part for those below the horizon, and what is below the sky for all, up to the horizon. */
	@Redirect(method = "renderSky(FI)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/WorldClient;getHorizon()D"))
	private double versionextra$lowerHorizon(final WorldClient world, final float partialTicks, final int pass) {
		double horizon = world.getHorizon();
		double eyes = Minecraft.getMinecraft().thePlayer.getPositionEyes(partialTicks).yCoord;
		this.versionextra$isLow = Heights.bottom(world) < HeightRange.OLD.bottom() && eyes < horizon;
		return this.versionextra$isLow ? eyes - 1.0 : horizon;
	}

	@Inject(method = "renderSky(FI)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;callList(I)V"),
			slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/WorldClient;getHorizon()D")))
	private void versionextra$colorLikeFog(final float partialTicks, final int pass, final CallbackInfo info) {
		if (this.versionextra$isLow) {
			FogColor.use(Minecraft.getMinecraft().entityRenderer);
		}
	}
}
