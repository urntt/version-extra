package com.urntt.versionextra.mixin.client.spear;

import com.urntt.versionextra.spear.ItemSpear;
import net.minecraft.client.entity.EntityPlayerSP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Holding out a spear neither slows players down nor keeps them from sprinting. */
@Mixin(EntityPlayerSP.class)
public abstract class SpearRunMixin {
	@Redirect(method = "onLivingUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityPlayerSP;isUsingItem()Z"))
	private boolean versionextra$isHeldUp(final EntityPlayerSP player) {
		return player.isUsingItem() && !ItemSpear.isSpear(player.getItemInUse());
	}
}
