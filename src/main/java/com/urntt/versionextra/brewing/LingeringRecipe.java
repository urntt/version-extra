package com.urntt.versionextra.brewing;

import com.urntt.versionextra.compat.VersionForge;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.brewing.IBrewingRecipe;

/** Dragon's breath makes splash potions linger. */
public final class LingeringRecipe implements IBrewingRecipe {
	@Override
	public boolean isInput(final ItemStack stack) {
		return stack.getItem() instanceof ItemPotion && ItemPotion.isSplash(stack.getMetadata());
	}

	@Override
	public boolean isIngredient(final ItemStack stack) {
		return stack.getItem() instanceof ItemDragonBreath;
	}

	/** The answer is {@code null} if nothing would change. */
	@Override
	public ItemStack getOutput(final ItemStack input, final ItemStack ingredient) {
		if (!this.isInput(input) || !this.isIngredient(ingredient)) {
			return null;
		}
		ItemStack lingering = VersionForge.lingering(input);
		return ItemStack.areItemStacksEqual(lingering, input) ? null : lingering;
	}
}
