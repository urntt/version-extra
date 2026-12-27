package com.urntt.versionextra.mixin.combat;

import com.urntt.versionextra.shield.ShieldBlocking;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What is different for players who use a shield. */
@Mixin(EntityPlayer.class)
public abstract class ShieldHolderMixin {
	@Shadow
	private ItemStack itemInUse;

	/** To 1.8.9, this means a sword, which halves the damage from every side. */
	@Inject(method = "isBlocking", at = @At("HEAD"), cancellable = true)
	private void versionextra$blockLikeShield(final CallbackInfoReturnable<Boolean> info) {
		if (ShieldBlocking.isShield(this.itemInUse)) {
			info.setReturnValue(false);
		}
	}
}
