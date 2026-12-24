package com.urntt.versionextra.mixin.item;

import com.urntt.versionextra.item.ItemElytra;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shift-clicking an elytra in the inventory puts it on, as with armor. */
@Mixin(ContainerPlayer.class)
public abstract class PlayerInventoryMixin extends Container {
	private static final int CHEST = 6;
	private static final int FIRST_CARRIED = 9;

	@Inject(method = "transferStackInSlot", at = @At("HEAD"), cancellable = true)
	private void versionextra$putWingsOn(final EntityPlayer player, final int index, final CallbackInfoReturnable<ItemStack> cir) {
		Slot from = this.inventorySlots.get(index);
		if (index < FIRST_CARRIED || !from.getHasStack() || !(from.getStack().getItem() instanceof ItemElytra)
				|| this.inventorySlots.get(CHEST).getHasStack()) {
			return;
		}
		ItemStack wings = from.getStack();
		this.inventorySlots.get(CHEST).putStack(wings.copy());
		from.putStack(null);
		cir.setReturnValue(wings);
	}
}
