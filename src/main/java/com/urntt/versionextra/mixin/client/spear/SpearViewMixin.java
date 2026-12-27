package com.urntt.versionextra.mixin.client.spear;

import com.urntt.versionextra.client.spear.SpearLooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Leaves out what the hand does with other items in first person, so that {@link SpearLooks} can move the spear. */
@Mixin(ItemRenderer.class)
public abstract class SpearViewMixin {
	@Shadow
	@Final
	private Minecraft mc;
	@Shadow
	private ItemStack itemToRender;

	@ModifyVariable(method = "transformFirstPersonItem", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float versionextra$lowerSpear(final float lowered) {
		return SpearLooks.lowered(this.mc.thePlayer, this.itemToRender, lowered);
	}

	@ModifyVariable(method = "transformFirstPersonItem", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private float versionextra$turnSpear(final float swing) {
		return SpearLooks.isStabbing(this.mc.thePlayer, this.itemToRender) ? 0.0F : swing;
	}

	@ModifyVariable(method = "doItemUsedTransformations", at = @At("HEAD"), argsOnly = true)
	private float versionextra$moveSpear(final float swing) {
		return SpearLooks.isStabbing(this.mc.thePlayer, this.itemToRender) ? 0.0F : swing;
	}
}
