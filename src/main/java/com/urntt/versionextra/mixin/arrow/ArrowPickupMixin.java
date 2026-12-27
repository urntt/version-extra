package com.urntt.versionextra.mixin.arrow;

import com.urntt.versionextra.arrow.EntitySpectralArrow;
import com.urntt.versionextra.item.ExtraItems;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Whoever picks a spectral arrow up gets one. */
@Mixin(EntityArrow.class)
public abstract class ArrowPickupMixin {
	@ModifyArg(method = "onCollideWithPlayer", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/player/InventoryPlayer;addItemStackToInventory(Lnet/minecraft/item/ItemStack;)Z"))
	private ItemStack versionextra$pickUp(final ItemStack arrow) {
		return (Object) this instanceof EntitySpectralArrow ? new ItemStack(ExtraItems.SPECTRAL_ARROW) : arrow;
	}
}
