package com.urntt.versionextra.mixin.combat;

import com.urntt.versionextra.shield.ShieldBlocking;
import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells shields where an explosion is. 1.8.9 only tells who caused it. */
@Mixin(Explosion.class)
public abstract class ExplosionOriginMixin {
	@Unique
	private static final String HURTS = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z";

	@Shadow
	@Final
	private World worldObj;
	@Shadow
	@Final
	private double explosionX;
	@Shadow
	@Final
	private double explosionY;
	@Shadow
	@Final
	private double explosionZ;
	@Shadow
	@Final
	private Entity exploder;

	@Inject(method = "doExplosionA", at = @At(value = "INVOKE", target = HURTS))
	private void versionextra$startAttack(final CallbackInfo info) {
		if (!this.worldObj.isRemote) {
			ShieldBlocking.startAttack(this.exploder != null ? this.exploder.getPositionVector()
					: new Vec3(this.explosionX, this.explosionY, this.explosionZ));
		}
	}

	@Inject(method = "doExplosionA", at = @At(value = "INVOKE", target = HURTS, shift = At.Shift.AFTER))
	private void versionextra$endAttack(final CallbackInfo info) {
		if (!this.worldObj.isRemote) {
			ShieldBlocking.endAttack();
		}
	}
}
