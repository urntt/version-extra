package com.urntt.versionextra.netherite;

import com.urntt.versionextra.VersionExtraMod;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

/** A piece of netherite armor. */
public final class ItemNetheriteArmor extends ItemArmor {
	private static final String TEXTURES = VersionExtraMod.MOD_ID + ":textures/entity/equipment/";
	private static final int LEGGINGS = 2;

	/** The {@code piece} counts from the head down. */
	public ItemNetheriteArmor(final int piece) {
		super(Netherite.ARMOR, 0, piece);
	}

	@Override
	public String getArmorTexture(final ItemStack stack, final Entity wearer, final int layer, final String type) {
		return TEXTURES + (layer == LEGGINGS ? "humanoid_leggings" : "humanoid") + "/netherite.png";
	}
}
