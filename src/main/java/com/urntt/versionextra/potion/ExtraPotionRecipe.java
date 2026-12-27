package com.urntt.versionextra.potion;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.brewing.IBrewingRecipe;

/** Makes the {@link ExtraPotion}s of awkward potions. */
public final class ExtraPotionRecipe implements IBrewingRecipe {
	@Override
	public boolean isInput(final ItemStack stack) {
		return stack.getItem() == Items.potionitem && ExtraPotion.isAwkward(stack.getMetadata());
	}

	@Override
	public boolean isIngredient(final ItemStack stack) {
		return ExtraPotion.madeWith(stack) != null;
	}

	/** The answer is {@code null} if nothing would change. */
	@Override
	public ItemStack getOutput(final ItemStack input, final ItemStack ingredient) {
		if (!this.isInput(input) || !this.isIngredient(ingredient)) {
			return null;
		}
		return new ItemStack(Items.potionitem, 1, ExtraPotion.madeWith(ingredient).brew(input.getMetadata()));
	}
}
