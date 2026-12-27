package com.urntt.versionextra.furnace;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.sound.ExtraSounds;
import java.util.function.Predicate;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraftforge.oredict.OreDictionary;

/** The furnaces that are twice as fast as others and burn fuel twice as fast, but only take some of what others do. */
public enum FastFurnace {
	/** For ores and for things made of metal. */
	BLAST_FURNACE("blast_furnace", "container.version-extra.blast_furnace", ExtraSounds.BLAST_FURNACE_CRACKLE) {
		@Override
		boolean isFor(final ItemStack input, final ItemStack result) {
			return isNamed(input, name -> name.startsWith("ore")) || isNamed(result, FastFurnace::isMetal) || isOwnMetal(result.getItem());
		}
	},
	/** For food. */
	SMOKER("smoker", "container.version-extra.smoker", ExtraSounds.SMOKER_SMOKE) {
		@Override
		boolean isFor(final ItemStack input, final ItemStack result) {
			return input.getItem() instanceof ItemFood && result.getItem() instanceof ItemFood;
		}
	};

	/** Half of what a furnace takes for an item. */
	public static final int TICKS = 100;
	private static final int FUEL_DIVISOR = 2;

	private final String window;
	private final String title;
	private final String sound;

	FastFurnace(final String id, final String title, final String sound) {
		this.window = VersionExtraMod.MOD_ID + ":" + id;
		this.title = title;
		this.sound = sound;
	}

	/** Whether it takes {@code input}, of which a furnace makes {@code result}. */
	abstract boolean isFor(ItemStack input, ItemStack result);

	/** By this, the server tells the client which window to show. */
	public String window() {
		return this.window;
	}

	/** The key of the title of the window. */
	String title() {
		return this.title;
	}

	/** What one can hear now and then while it burns. */
	String sound() {
		return this.sound;
	}

	/** What it makes of {@code input}, or {@code null}. */
	public ItemStack resultOf(final ItemStack input) {
		ItemStack result = input == null ? null : FurnaceRecipes.instance().getSmeltingResult(input);
		return result != null && this.isFor(input, result) ? result : null;
	}

	/** How long it burns with one of {@code fuel}. */
	public static int burnTicks(final ItemStack fuel) {
		return TileEntityFurnace.getItemBurnTime(fuel) / FUEL_DIVISOR;
	}

	/** Whether one of the names that Forge gives {@code stack} for recipes fits. */
	private static boolean isNamed(final ItemStack stack, final Predicate<String> name) {
		for (int id : OreDictionary.getOreIDs(stack)) {
			if (name.test(OreDictionary.getOreName(id))) {
				return true;
			}
		}
		return false;
	}

	/** Bricks are "ingots" as well for Forge. */
	private static boolean isMetal(final String name) {
		return name.startsWith("nugget") || name.startsWith("ingot") && !name.startsWith("ingotBrick");
	}

	private static boolean isOwnMetal(final Item item) {
		return item == ExtraItems.COPPER_INGOT || item == ExtraItems.COPPER_NUGGET || item == ExtraItems.NETHERITE_SCRAP;
	}
}
