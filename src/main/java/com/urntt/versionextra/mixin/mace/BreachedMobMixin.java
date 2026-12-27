package com.urntt.versionextra.mixin.mace;

import com.urntt.versionextra.mace.Breach;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.Shadow;

/** The armor of mobs that are hit with a mace: see {@link Breach}. */
@Mixin(EntityLivingBase.class)
public abstract class BreachedMobMixin {
	@Shadow
	protected abstract float applyArmorCalculations(DamageSource source, float damage);

	@Redirect(method = "damageEntity", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/EntityLivingBase;applyArmorCalculations(Lnet/minecraft/util/DamageSource;F)F"))
	private float versionextra$breach(final EntityLivingBase self, final DamageSource source, final float damage) {
		return Breach.pierce(source, damage, this.applyArmorCalculations(source, damage));
	}
}
