package com.urntt.versionextra.mixin.enchantment;

import com.urntt.versionextra.enchantment.EnchantableWeapon;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets each {@link EnchantableWeapon} say which of the game's enchantments it takes. */
@Mixin(Enchantment.class)
public abstract class SupportedWeaponsMixin {
	@Inject(method = "canApply", at = @At("RETURN"), cancellable = true)
	private void versionextra$applyAtAnvil(final ItemStack stack, final CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValue() && this.versionextra$isTakenBy(stack, false)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "canApplyAtEnchantingTable", remap = false, at = @At("RETURN"), cancellable = true)
	private void versionextra$applyAtTable(final ItemStack stack, final CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValue() && this.versionextra$isTakenBy(stack, true)) {
			cir.setReturnValue(true);
		}
	}

	@Unique
	private boolean versionextra$isTakenBy(final ItemStack stack, final boolean isAtTable) {
		return stack.getItem() instanceof EnchantableWeapon
				&& ((EnchantableWeapon) stack.getItem()).takes((Enchantment) (Object) this, isAtTable);
	}
}
