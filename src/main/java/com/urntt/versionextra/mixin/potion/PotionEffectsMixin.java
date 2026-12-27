package com.urntt.versionextra.mixin.potion;

import com.urntt.versionextra.potion.ExtraPotion;
import java.util.List;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What the {@link ExtraPotion}s do. */
@Mixin(PotionHelper.class)
public abstract class PotionEffectsMixin {
	@Inject(method = "getPotionEffects", at = @At("HEAD"), cancellable = true)
	private static void versionextra$getEffects(final int metadata, final boolean areAllAsked, final CallbackInfoReturnable<List<PotionEffect>> cir) {
		ExtraPotion potion = ExtraPotion.of(metadata);
		if (potion != null) {
			cir.setReturnValue(potion.effects(metadata));
		}
	}
}
