package com.urntt.versionextra.mixin.client.trim;

import com.urntt.versionextra.client.trim.ExactColor;
import net.minecraftforge.fml.client.config.GuiUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Draws the lines about trims in the colors of their materials. */
@Mixin(value = GuiUtils.class, remap = false)
public abstract class TooltipColorMixin {
	@Unique
	private static final String versionextra$DRAW = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;FFI)I";

	/** Comes first, as the mark is gone once the text is replaced. */
	@ModifyArg(method = "drawHoveringText", at = @At(value = "INVOKE", target = versionextra$DRAW, remap = true), index = 3)
	private static int versionextra$color(final String line, final float x, final float y, final int color) {
		return ExactColor.color(line, color);
	}

	@ModifyArg(method = "drawHoveringText", at = @At(value = "INVOKE", target = versionextra$DRAW, remap = true), index = 0)
	private static String versionextra$text(final String line) {
		return ExactColor.text(line);
	}
}
