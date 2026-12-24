package com.urntt.versionextra.mixin.combat;

import com.urntt.versionextra.shield.Fire;
import com.urntt.versionextra.shield.ShieldBlocking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A burning arrow does not set someone on fire whose shield it hits ({@code AbstractArrow.onHitEntity}). */
@Mixin(EntityArrow.class)
public abstract class BurningArrowMixin extends Entity {
	@Unique
	private static final String HURTS = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z";

	/** Who burns because of the arrow, and for how long they would have burned without it. */
	@Unique
	private Entity versionextra$victim;
	@Unique
	private int versionextra$fire;

	private BurningArrowMixin(final World world) {
		super(world);
	}

	/** 1.8.9 sets the fire before it knows whether the arrow hurts. */
	@Redirect(method = "onUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;setFire(I)V"))
	private void versionextra$setFire(final Entity victim, final int seconds) {
		this.versionextra$victim = victim;
		this.versionextra$fire = Fire.ticks(victim);
		victim.setFire(seconds);
	}

	@Inject(method = "onUpdate", at = @At(value = "INVOKE", target = HURTS))
	private void versionextra$startAttack(final CallbackInfo info) {
		if (!this.worldObj.isRemote) {
			ShieldBlocking.startAttack(null);
		}
	}

	@Inject(method = "onUpdate", at = @At(value = "INVOKE", target = HURTS, shift = At.Shift.AFTER))
	private void versionextra$endAttack(final CallbackInfo info) {
		if (!this.worldObj.isRemote && ShieldBlocking.endAttack() && this.versionextra$victim != null) {
			Fire.set(this.versionextra$victim, this.versionextra$fire);
		}
		this.versionextra$victim = null;
	}
}
