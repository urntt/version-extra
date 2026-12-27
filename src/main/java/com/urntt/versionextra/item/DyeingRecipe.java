package com.urntt.versionextra.item;

import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

/** Gives a bundle or a shulker box another color with a dye ({@code TransmuteRecipe}). */
public final class DyeingRecipe implements IRecipe {
	@Override
	public boolean matches(final InventoryCrafting grid, final World world) {
		return this.getCraftingResult(grid) != null;
	}

	@Override
	public ItemStack getCraftingResult(final InventoryCrafting grid) {
		ItemStack dyed = null;
		ItemStack dye = null;
		for (int slot = 0; slot < grid.getSizeInventory(); slot++) {
			ItemStack stack = grid.getStackInSlot(slot);
			if (stack == null) {
				continue;
			}
			if (dye == null && stack.getItem() == Items.dye) {
				dye = stack;
			} else if (dyed == null && Dyeable.of(stack) != null) {
				dyed = stack;
			} else {
				return null;
			}
		}
		if (dyed == null || dye == null) {
			return null;
		}
		ItemStack result = Dyeable.of(dyed).withColor(dyed, EnumDyeColor.byDyeDamage(dye.getMetadata()));
		return result.getItem() == dyed.getItem() ? null : result;
	}

	@Override
	public int getRecipeSize() {
		return 2;
	}

	/** Which one it is depends on what goes in. */
	@Override
	public ItemStack getRecipeOutput() {
		return null;
	}

	@Override
	public ItemStack[] getRemainingItems(final InventoryCrafting grid) {
		return ForgeHooks.defaultRecipeGetRemainingItems(grid);
	}
}
