package com.urntt.versionextra.mixin.effect;

import com.urntt.versionextra.effect.EffectEvents;
import com.urntt.versionextra.effect.ExtraEffect;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells when someone with an {@link ExtraEffect} is hurt or gone, and who cannot have one. */
@Mixin(EntityLivingBase.class)
public abstract class LivingEffectsMixin {
	@Inject(method = "onDeathUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;setDead()V"))
	private void versionextra$tellRemoval(final CallbackInfo info) {
		EffectEvents.onRemoved(this.versionextra$self());
	}

	@Inject(method = "attackEntityFrom", at = @At("RETURN"))
	private void versionextra$tellHurt(final DamageSource source, final float amount, final CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValue()) {
			EffectEvents.onHurt(this.versionextra$self());
		}
	}

	@Inject(method = "isPotionApplicable", at = @At("RETURN"), cancellable = true)
	private void versionextra$resist(final PotionEffect effect, final CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValue() && !ExtraEffect.isPossible(this.versionextra$self(), effect)) {
			cir.setReturnValue(false);
		}
	}

	@Unique
	private EntityLivingBase versionextra$self() {
		return (EntityLivingBase) (Object) this;
	}
}
