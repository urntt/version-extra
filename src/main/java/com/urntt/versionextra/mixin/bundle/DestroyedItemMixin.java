package com.urntt.versionextra.mixin.bundle;

import com.urntt.versionextra.item.HeldItems;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What is in a dropped bundle or shulker box falls out when something destroys it ({@code onDestroyed}). */
@Mixin(EntityItem.class)
public abstract class DestroyedItemMixin {
	@Inject(method = "attackEntityFrom", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/item/EntityItem;setDead()V"))
	private void versionextra$spill(final DamageSource source, final float amount, final CallbackInfoReturnable<Boolean> info) {
		HeldItems.spill((EntityItem) (Object) this);
	}
}
