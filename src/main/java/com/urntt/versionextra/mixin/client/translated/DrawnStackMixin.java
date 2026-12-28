package com.urntt.versionextra.mixin.client.translated;

import com.urntt.versionextra.client.translated.OriginalItems;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Draws what the items in windows were. */
@Mixin(RenderItem.class)
public abstract class DrawnStackMixin {
	@ModifyVariable(method = {"renderItemAndEffectIntoGUI", "renderItemIntoGUI", "renderItemOverlayIntoGUI"}, at = @At("HEAD"), argsOnly = true)
	private ItemStack versionextra$drawOriginal(final ItemStack stack) {
		return OriginalItems.shown(stack);
	}
}
