package com.urntt.versionextra.mixin.glide;

import com.urntt.versionextra.glide.Gliding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFirework;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A gliding player who clicks on a block uses the rocket for themselves, see {@link ItemUseMixin}. */
@Mixin(ItemFirework.class)
public abstract class FireworkMixin {
	@Inject(method = "onItemUse", at = @At("HEAD"), cancellable = true)
	private void versionextra$keepForGliding(final ItemStack stack, final EntityPlayer player, final World world, final BlockPos place,
			final EnumFacing side, final float x, final float y, final float z, final CallbackInfoReturnable<Boolean> cir) {
		if (Gliding.isGliding(player)) {
			cir.setReturnValue(false);
		}
	}
}
