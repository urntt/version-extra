package com.urntt.versionextra.mixin.effect;

import com.urntt.versionextra.effect.EffectEvents;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityCreeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A creeper that explodes is gone without dying first. */
@Mixin(EntityCreeper.class)
public abstract class CreeperEffectsMixin {
	@Inject(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/monster/EntityCreeper;setDead()V"))
	private void versionextra$tellRemoval(final CallbackInfo info) {
		EffectEvents.onRemoved((EntityLivingBase) (Object) this);
	}
}
