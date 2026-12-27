package com.urntt.versionextra.gametest.mixin;

import com.urntt.versionextra.gametest.WindowFocus;
import net.minecraft.client.renderer.EntityRenderer;
import org.lwjgl.opengl.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EntityRenderer.class)
public abstract class WindowFocusMixin {
	@Redirect(method = "updateCameraAndRender", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/Display;isActive()Z", remap = false))
	private boolean versionextra$pretendFocus() {
		return WindowFocus.isPretended() || Display.isActive();
	}
}
