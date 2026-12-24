package com.urntt.versionextra.mixin.combat;

import com.urntt.versionextra.shield.ShieldBlocking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityWitherSkull;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A wither's skull does nothing to someone whose shield it hits. To 1.8.9, its damage comes from where the wither is. */
@Mixin(EntityWitherSkull.class)
public abstract class WitherSkullMixin extends Entity {
	@Unique
	private static final String HURTS = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z";

	@Unique
	private boolean versionextra$blocked;

	private WitherSkullMixin(final World world) {
		super(world);
	}

	@Inject(method = "onImpact", at = @At(value = "INVOKE", target = HURTS))
	private void versionextra$startAttack(final MovingObjectPosition hit, final CallbackInfo info) {
		ShieldBlocking.startAttack(this.getPositionVector());
	}

	@Inject(method = "onImpact", at = @At(value = "INVOKE", target = HURTS, shift = At.Shift.AFTER))
	private void versionextra$endAttack(final MovingObjectPosition hit, final CallbackInfo info) {
		this.versionextra$blocked = ShieldBlocking.endAttack();
	}

	@Redirect(method = "onImpact", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/EntityLivingBase;addPotionEffect(Lnet/minecraft/potion/PotionEffect;)V"))
	private void versionextra$wither(final EntityLivingBase victim, final PotionEffect effect) {
		if (!this.versionextra$blocked) {
			victim.addPotionEffect(effect);
		}
	}
}
