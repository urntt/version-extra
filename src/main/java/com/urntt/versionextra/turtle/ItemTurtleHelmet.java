package com.urntt.versionextra.turtle;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.item.ItemExtraArmor;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;

/** A turtle shell, with which one has air for ten more seconds ({@code Player.turtleHelmetTick}). */
public final class ItemTurtleHelmet extends ItemExtraArmor {
	/** Made of scutes. There are only helmets, but the newer game has numbers for the rest as well. */
	public static final ArmorMaterial MATERIAL = EnumHelper.addArmorMaterial("TURTLE", VersionExtraMod.MOD_ID + ":turtle_scute", 25,
			new int[] {2, 6, 5, 2}, 9);
	private static final int BREATH_TICKS = 200;

	public ItemTurtleHelmet() {
		super(MATERIAL, "turtle_scute", 0);
	}

	/** Called when all items exist. */
	public static void register() {
		MATERIAL.customCraftingMaterial = ExtraItems.TURTLE_SCUTE;
	}

	/** Runs out once the player is under water. */
	@Override
	public void onArmorTick(final World world, final EntityPlayer player, final ItemStack stack) {
		if (!world.isRemote && !player.isInsideOfMaterial(Material.water)) {
			player.addPotionEffect(new PotionEffect(Potion.waterBreathing.id, BREATH_TICKS, 0, false, false));
		}
	}
}
