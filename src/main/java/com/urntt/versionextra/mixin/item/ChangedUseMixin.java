package com.urntt.versionextra.mixin.item;

import com.urntt.versionextra.hand.ItemUse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Players go on using some items that change meanwhile. */
@Mixin(EntityPlayer.class)
public abstract class ChangedUseMixin {
	@Shadow
	private ItemStack itemInUse;

	@Inject(method = "onUpdate", at = @At("HEAD"))
	private void versionextra$goOnUsing(final CallbackInfo info) {
		this.itemInUse = ItemUse.goOn((EntityPlayer) (Object) this, this.itemInUse);
	}
}
