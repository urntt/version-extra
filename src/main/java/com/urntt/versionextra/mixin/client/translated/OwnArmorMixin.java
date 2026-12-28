package com.urntt.versionextra.mixin.client.translated;

import com.urntt.versionextra.client.translated.OriginalItems;
import net.minecraft.client.renderer.entity.layers.LayerArmorBase;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Draws what the player's own armor was. */
@Mixin(LayerArmorBase.class)
public abstract class OwnArmorMixin {
	@Inject(method = "getCurrentArmor", at = @At("RETURN"), cancellable = true)
	private void versionextra$wearOriginal(final EntityLivingBase wearer, final int slot, final CallbackInfoReturnable<ItemStack> info) {
		ItemStack shown = OriginalItems.shown(info.getReturnValue());
		if (shown != info.getReturnValue()) {
			info.setReturnValue(shown);
		}
	}
}
