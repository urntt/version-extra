package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Growth;
import net.minecraft.block.BlockMushroom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets huge mushrooms grow at all heights. */
@Mixin(BlockMushroom.class)
public abstract class GrownMushroomMixin {
	@Inject(method = "generateBigMushroom", at = @At("HEAD"))
	private void versionextra$beginToGrow(final CallbackInfoReturnable<Boolean> cir) {
		Growth.begin();
	}

	@Inject(method = "generateBigMushroom", at = @At("RETURN"))
	private void versionextra$endToGrow(final CallbackInfoReturnable<Boolean> cir) {
		Growth.end();
	}
}
