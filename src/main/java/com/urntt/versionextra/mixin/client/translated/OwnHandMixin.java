package com.urntt.versionextra.mixin.client.translated;

import com.urntt.versionextra.client.translated.OriginalItems;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Puts what the player's own item was into their hand. */
@Mixin(ItemRenderer.class)
public abstract class OwnHandMixin {
	@ModifyVariable(method = "updateEquippedItem", at = @At("STORE"), ordinal = 0)
	private ItemStack versionextra$holdOriginal(final ItemStack held) {
		return OriginalItems.shown(held);
	}

	@ModifyVariable(method = "renderItem(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;"
			+ "Lnet/minecraft/client/renderer/block/model/ItemCameraTransforms$TransformType;)V", at = @At("HEAD"), argsOnly = true)
	private ItemStack versionextra$drawOriginal(final ItemStack stack) {
		return OriginalItems.shown(stack);
	}
}
