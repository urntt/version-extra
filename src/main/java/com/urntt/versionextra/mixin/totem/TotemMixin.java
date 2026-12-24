package com.urntt.versionextra.mixin.totem;

import com.urntt.versionextra.totem.Totem;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Asks for a totem of undying before someone dies. */
@Mixin(EntityLivingBase.class)
public abstract class TotemMixin {
	/** The game only looks up the sound of dying once no health is left. */
	@Inject(method = "attackEntityFrom", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/EntityLivingBase;getDeathSound()Ljava/lang/String;"), cancellable = true)
	private void versionextra$useTotem(final DamageSource source, final float amount, final CallbackInfoReturnable<Boolean> cir) {
		if (Totem.save((EntityLivingBase) (Object) this, source)) {
			cir.setReturnValue(true);
		}
	}
}
