package com.urntt.versionextra.mixin.enchantment;

import com.urntt.versionextra.enchantment.ExtraEnchantment;
import java.util.Map;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets enchanting tables and fishing choose an {@link ExtraEnchantment}, too. The game's list of enchantments does not
 * have them, since it also fills chests.
 */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantingMixin {
	@Inject(method = "mapEnchantmentData", at = @At("RETURN"), cancellable = true)
	private static void versionextra$offerMore(final int cost, final ItemStack stack,
			final CallbackInfoReturnable<Map<Integer, EnchantmentData>> cir) {
		cir.setReturnValue(ExtraEnchantment.addTo(cir.getReturnValue(), cost, stack));
	}
}
