package com.urntt.versionextra.mixin.item;

import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.item.ItemElytra;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets players put an elytra on an armor stand's back instead of into its hand. */
@Mixin(EntityArmorStand.class)
public abstract class ArmorStandMixin {
	@Unique
	private boolean versionextra$getsWings;

	@Inject(method = "interactAt", at = @At("HEAD"))
	private void versionextra$lookForWings(final EntityPlayer player, final Vec3 place, final CallbackInfoReturnable<Boolean> cir) {
		ItemStack held = player.getCurrentEquippedItem();
		this.versionextra$getsWings = held != null && held.getItem() instanceof ItemElytra;
	}

	/** The slot that the held item belongs in, right after the game has found it. */
	@ModifyVariable(method = "interactAt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/item/EntityArmorStand;isSmall()Z", ordinal = 0), ordinal = 0)
	private int versionextra$wingsSlot(final int slot) {
		return this.versionextra$getsWings ? Gliding.CHEST_SLOT : slot;
	}
}
