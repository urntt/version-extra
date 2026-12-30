package com.urntt.versionextra.client.height;

import com.urntt.versionextra.mixin.client.height.FogColorAccessor;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;

/** The color of the fog in the picture that is being drawn. */
public final class FogColor {
	private FogColor() {
	}

	/** Draws what follows in that color. */
	public static void use(final EntityRenderer renderer) {
		FogColorAccessor fog = (FogColorAccessor) renderer;
		GlStateManager.color(fog.versionextra$fogRed(), fog.versionextra$fogGreen(), fog.versionextra$fogBlue());
	}
}
