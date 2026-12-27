package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.GROUND;
import static com.urntt.versionextra.gametest.TestWorld.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.util.BlockPos;

/** What brewing stands make. */
final class Brewing {
	private static final BlockPos STAND = new BlockPos(-6, GROUND, 6);
	private static final int INGREDIENT = 3;

	private Brewing() {
	}

	static ItemStack potion(final int metadata) {
		return new ItemStack(Items.potionitem, 1, metadata);
	}

	/** Lets a brewing stand brew, and returns the potion, or {@code null} if it would not start. */
	static ItemStack brew(final MinecraftServer server, final ItemStack potion, final ItemStack ingredient) {
		world(server).setBlockState(STAND, Blocks.brewing_stand.getDefaultState());
		TileEntityBrewingStand stand = (TileEntityBrewingStand) world(server).getTileEntity(STAND);
		stand.clear();
		stand.setInventorySlotContents(0, potion.copy());
		stand.setInventorySlotContents(INGREDIENT, ingredient.copy());
		boolean brews = (boolean) Internals.call(Internals.method(TileEntityBrewingStand.class, "canBrew"), stand);
		if (brews) {
			Internals.call(Internals.method(TileEntityBrewingStand.class, "brewPotions"), stand);
			check(stand.getStackInSlot(INGREDIENT) == null, "the ingredient should be used up");
		}
		ItemStack brewed = stand.getStackInSlot(0);
		stand.clear();
		return brews ? brewed : null;
	}

	static void expect(final String what, final ItemStack brewed, final String expected) {
		String made = brewed == null ? "nothing" : describe(brewed);
		LOGGER.info("What {} makes: {}", what, made);
		check(made.equals(expected), what + " should make " + expected + ", not " + made);
	}

	static String describe(final ItemStack potion) {
		return (ItemPotion.isSplash(potion.getMetadata()) ? "throw: " : "drink: ") + describe(Items.potionitem.getEffects(potion));
	}

	static String describe(final Iterable<PotionEffect> effects) {
		List<String> texts = new ArrayList<>();
		for (PotionEffect effect : effects) {
			String name = effect.getPotionID() == Potion.moveSlowdown.id ? "slowness" : effect.getPotionID() == Potion.resistance.id ? "resistance"
					: effect.getEffectName();
			texts.add(name + " " + (effect.getAmplifier() + 1) + " for " + effect.getDuration());
		}
		return String.join(", ", texts);
	}
}
