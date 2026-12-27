package com.urntt.versionextra.mixin.arrow;

import com.urntt.versionextra.arrow.Ammunition;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets players draw and loose a bow who only have spectral arrows. */
@Mixin(ItemBow.class)
public abstract class BowMixin {
	@Redirect(method = {"onItemRightClick", "onPlayerStoppedUsing"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/player/InventoryPlayer;hasItem(Lnet/minecraft/item/Item;)Z"))
	private boolean versionextra$hasArrows(final InventoryPlayer inventory, final Item arrow) {
		return inventory.hasItem(arrow) || Ammunition.next(inventory.player) != null;
	}
}
