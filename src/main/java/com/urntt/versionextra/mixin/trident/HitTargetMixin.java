package com.urntt.versionextra.mixin.trident;

import com.urntt.versionextra.trident.Impaling;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets {@link Impaling} know whom a player hits. */
@Mixin(EntityPlayer.class)
public abstract class HitTargetMixin {
	@Inject(method = "attackTargetEntityWithCurrentItem", at = @At("HEAD"))
	private void versionextra$startHit(final Entity target, final CallbackInfo info) {
		Impaling.start(target);
	}

	@Inject(method = "attackTargetEntityWithCurrentItem", at = @At("RETURN"))
	private void versionextra$endHit(final Entity target, final CallbackInfo info) {
		Impaling.end();
	}
}
