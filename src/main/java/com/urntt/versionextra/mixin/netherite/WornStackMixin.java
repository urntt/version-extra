package com.urntt.versionextra.mixin.netherite;

import com.urntt.versionextra.netherite.BurntPlayer;
import com.urntt.versionextra.netherite.ItemNetheriteArmor;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fire does not wear netherite armor down ({@code ItemStack.canBeHurtBy}). */
@Mixin(ItemStack.class)
public abstract class WornStackMixin {
	@Shadow
	public abstract Item getItem();

	@Inject(method = "damageItem", at = @At("HEAD"), cancellable = true)
	private void versionextra$resistFire(final int amount, final EntityLivingBase wearer, final CallbackInfo ci) {
		if (wearer instanceof BurntPlayer && ((BurntPlayer) wearer).versionextra$isBurnt() && this.getItem() instanceof ItemNetheriteArmor) {
			ci.cancel();
		}
	}
}
