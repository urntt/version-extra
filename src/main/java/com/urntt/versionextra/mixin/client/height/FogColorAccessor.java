package com.urntt.versionextra.mixin.client.height;

import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads the color of the fog. */
@Mixin(EntityRenderer.class)
public interface FogColorAccessor {
	@Accessor("fogColorRed")
	float versionextra$fogRed();

	@Accessor("fogColorGreen")
	float versionextra$fogGreen();

	@Accessor("fogColorBlue")
	float versionextra$fogBlue();
}
