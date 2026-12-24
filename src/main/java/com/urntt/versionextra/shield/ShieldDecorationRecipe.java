package com.urntt.versionextra.shield;

import com.urntt.versionextra.item.ExtraItems;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.tileentity.TileEntityBanner;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

/** Puts a banner on a shield without patterns ({@code ShieldDecorationRecipe}). */
public final class ShieldDecorationRecipe implements IRecipe {
	@Override
	public boolean matches(final InventoryCrafting grid, final World world) {
		return this.getCraftingResult(grid) != null;
	}

	@Override
	public ItemStack getCraftingResult(final InventoryCrafting grid) {
		ItemStack shield = null;
		ItemStack banner = null;
		for (int slot = 0; slot < grid.getSizeInventory(); slot++) {
			ItemStack stack = grid.getStackInSlot(slot);
			if (stack == null) {
				continue;
			}
			if (banner == null && stack.getItem() == Items.banner) {
				banner = stack;
			} else if (shield == null && stack.getItem() == ExtraItems.SHIELD && ShieldDecoration.patterns(stack).hasNoTags()) {
				shield = stack;
			} else {
				return null;
			}
		}
		return shield == null || banner == null ? null
				: ShieldDecoration.decorate(shield, banner, EnumDyeColor.byDyeDamage(TileEntityBanner.getBaseColor(banner)));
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
