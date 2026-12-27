package com.urntt.versionextra.mixin.client.bundle;

import com.urntt.versionextra.client.bundle.BundleTooltip;
import java.util.List;
import net.minecraft.client.gui.FontRenderer;
import net.minecraftforge.fml.client.config.GuiUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws what is in a bundle into its tooltip. */
@Mixin(value = GuiUtils.class, remap = false)
public abstract class TooltipPictureMixin {
	@ModifyArg(method = "drawHoveringText", at = @At(value = "INVOKE", remap = true,
			target = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;FFI)I"), index = 2)
	private static float versionextra$findPlace(final String line, final float x, final float y, final int color) {
		BundleTooltip.findPlace(line, x, y);
		return y;
	}

	@Inject(method = "drawHoveringText", at = @At("RETURN"))
	private static void versionextra$drawPicture(final List<String> lines, final int mouseX, final int mouseY, final int screenWidth,
			final int screenHeight, final int maxTextWidth, final FontRenderer font, final CallbackInfo info) {
		BundleTooltip.draw(screenWidth, screenHeight);
	}
}
