package com.urntt.versionextra.mixin.item;

import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.item.ItemElytra;
import net.minecraft.entity.EntityLiving;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells dispensers and mobs that an elytra is worn on the chest. */
@Mixin(EntityLiving.class)
public abstract class ChestSlotMixin {
	@Inject(method = "getArmorPosition", at = @At("HEAD"), cancellable = true)
	private static void versionextra$wingsSlot(final ItemStack stack, final CallbackInfoReturnable<Integer> cir) {
		if (stack.getItem() instanceof ItemElytra) {
			cir.setReturnValue(Gliding.CHEST_SLOT);
		}
	}
}
