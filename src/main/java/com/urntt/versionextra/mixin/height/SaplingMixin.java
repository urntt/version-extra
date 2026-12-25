package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Growth;
import net.minecraft.block.BlockSapling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets saplings grow at all heights. */
@Mixin(BlockSapling.class)
public abstract class SaplingMixin {
	@Inject(method = "generateTree", at = @At("HEAD"))
	private void versionextra$beginToGrow(final CallbackInfo ci) {
		Growth.begin();
	}

	@Inject(method = "generateTree", at = @At("RETURN"))
	private void versionextra$endToGrow(final CallbackInfo ci) {
		Growth.end();
	}
}
