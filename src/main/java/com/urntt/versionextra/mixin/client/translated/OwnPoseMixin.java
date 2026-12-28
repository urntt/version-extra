package com.urntt.versionextra.mixin.client.translated;

import com.urntt.versionextra.client.translated.OriginalItems;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Lets the player's own body hold what their item was. */
@Mixin(RenderPlayer.class)
public abstract class OwnPoseMixin {
	@ModifyVariable(method = "setModelVisibilities", at = @At("STORE"), ordinal = 0)
	private ItemStack versionextra$holdOriginal(final ItemStack held) {
		return OriginalItems.shown(held);
	}
}
