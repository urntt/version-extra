package com.urntt.versionextra.mixin.concrete;

import com.urntt.versionextra.concrete.BlockConcretePowder;
import net.minecraft.entity.item.EntityFallingBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Falling concrete powder does not sink in water. */
@Mixin(EntityFallingBlock.class)
public abstract class FallingPowderMixin {
	@Inject(method = "onUpdate", cancellable = true, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/item/EntityFallingBlock;moveEntity(DDD)V", shift = At.Shift.AFTER))
	private void versionextra$landInWater(final CallbackInfo info) {
		EntityFallingBlock self = (EntityFallingBlock) (Object) this;
		if (!self.worldObj.isRemote && BlockConcretePowder.landInWater(self)) {
			info.cancel();
		}
	}
}
