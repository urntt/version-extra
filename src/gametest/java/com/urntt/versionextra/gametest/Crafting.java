package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.world;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.server.MinecraftServer;

/** What crafting tables and furnaces make. */
final class Crafting {
	private Crafting() {
	}

	/** What the items make in a crafting table that they fill from the top left, or {@code null}. */
	static ItemStack craft(final MinecraftServer server, final ItemStack... stacks) {
		InventoryCrafting grid = new InventoryCrafting(new Container() {
			@Override
			public boolean canInteractWith(final EntityPlayer player) {
				return true;
			}
		}, 3, 3);
		for (int slot = 0; slot < stacks.length; slot++) {
			grid.setInventorySlotContents(slot, stacks[slot]);
		}
		return CraftingManager.getInstance().findMatchingRecipe(grid, world(server));
	}

	static void checkMade(final ItemStack made, final Item item, final int count) {
		check(made != null && made.getItem() == item && made.stackSize == count, item.getUnlocalizedName() + " should be made, not " + made);
	}

	/** A furnace makes one {@code item} of {@code stack} and gives {@code experience} for it. */
	static void checkSmelted(final ItemStack stack, final Item item, final float experience) {
		ItemStack smelted = FurnaceRecipes.instance().getSmeltingResult(stack);
		checkMade(smelted, item, 1);
		check(FurnaceRecipes.instance().getSmeltingExperience(smelted) == experience, stack + " should give " + experience + " experience, not "
				+ FurnaceRecipes.instance().getSmeltingExperience(smelted));
	}
}
