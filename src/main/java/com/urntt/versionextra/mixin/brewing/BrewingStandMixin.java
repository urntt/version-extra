package com.urntt.versionextra.mixin.brewing;

import com.urntt.versionextra.brewing.ItemDragonBreath;
import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBrewingStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Drops the empty bottle of dragon's breath while more of it is in the brewing stand. */
@Mixin(TileEntityBrewingStand.class)
public abstract class BrewingStandMixin extends TileEntity {
	@Shadow
	private ItemStack[] brewingItemStacks;

	@Inject(method = "brewPotions", at = @At(value = "INVOKE", remap = false, target = "Lnet/minecraftforge/common/brewing/BrewingRecipeRegistry;"
			+ "brewPotions([Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;[I)V"))
	private void versionextra$dropBottle(final CallbackInfo ci) {
		ItemStack ingredient = this.brewingItemStacks[3];
		if (ingredient.getItem() instanceof ItemDragonBreath && ingredient.stackSize > 1) {
			Block.spawnAsEntity(this.worldObj, this.pos, new ItemStack(Items.glass_bottle));
		}
	}
}
