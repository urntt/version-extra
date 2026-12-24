package com.urntt.versionextra.mixin.netherite;

import com.urntt.versionextra.netherite.BurntPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers what hurts a player for as long as their armor protects them. */
@Mixin(EntityPlayer.class)
public abstract class BurntPlayerMixin implements BurntPlayer {
	@Unique
	private boolean versionextra$isBurnt;

	@Override
	public boolean versionextra$isBurnt() {
		return this.versionextra$isBurnt;
	}

	@Inject(method = "damageEntity", at = @At("HEAD"))
	private void versionextra$remember(final DamageSource source, final float amount, final CallbackInfo ci) {
		this.versionextra$isBurnt = source.isFireDamage();
	}

	@Inject(method = "damageEntity", at = @At("RETURN"))
	private void versionextra$forget(final CallbackInfo ci) {
		this.versionextra$isBurnt = false;
	}
}
