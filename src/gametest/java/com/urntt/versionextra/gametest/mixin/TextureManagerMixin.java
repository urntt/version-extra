package com.urntt.versionextra.gametest.mixin;

import com.urntt.versionextra.gametest.DrawnTextures;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells {@link DrawnTextures} of every texture that is drawn with. */
@Mixin(TextureManager.class)
public abstract class TextureManagerMixin {
	@Inject(method = "bindTexture", at = @At("HEAD"))
	private void versionextra$recordTexture(final ResourceLocation texture, final CallbackInfo ci) {
		DrawnTextures.record(texture);
	}
}
