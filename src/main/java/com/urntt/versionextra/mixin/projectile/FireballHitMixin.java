package com.urntt.versionextra.mixin.projectile;

import com.urntt.versionextra.projectile.BlockHits;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.util.MovingObjectPosition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Tells a block that a fireball or a wither skull hit it. */
@Mixin(EntityFireball.class)
public abstract class FireballHitMixin {
	@ModifyArg(method = "onUpdate", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/projectile/EntityFireball;onImpact(Lnet/minecraft/util/MovingObjectPosition;)V"))
	private MovingObjectPosition versionextra$hitBlock(final MovingObjectPosition target) {
		BlockHits.hit((Entity) (Object) this, target);
		return target;
	}
}
