package com.urntt.versionextra.mixin.potion;

import com.urntt.versionextra.potion.ExtraPotion;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What the {@link ExtraPotion}s are called. */
@Mixin(ItemPotion.class)
public abstract class PotionNameMixin {
	@Inject(method = "getItemStackDisplayName", at = @At("RETURN"), cancellable = true)
	private void versionextra$name(final ItemStack stack, final CallbackInfoReturnable<String> cir) {
		ExtraPotion potion = ExtraPotion.of(stack.getMetadata());
		if (potion != null) {
			cir.setReturnValue(potion.rename(cir.getReturnValue(), potion.effects(stack.getMetadata()).get(0)));
		}
	}
}
