package com.urntt.versionextra.item;

import com.urntt.versionextra.VersionExtraMod;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

/** A piece of armor whose textures are where the newer game has them. */
public class ItemExtraArmor extends ItemArmor {
	private static final String TEXTURES = VersionExtraMod.MOD_ID + ":textures/entity/equipment/";
	private static final int LEGGINGS = 2;

	private final String texture;

	/** The {@code texture} is the name of the files, and the {@code piece} counts from the head down. */
	public ItemExtraArmor(final ArmorMaterial material, final String texture, final int piece) {
		super(material, 0, piece);
		this.texture = "/" + texture + ".png";
	}

	@Override
	public String getArmorTexture(final ItemStack stack, final Entity wearer, final int layer, final String type) {
		return TEXTURES + (layer == LEGGINGS ? "humanoid_leggings" : "humanoid") + this.texture;
	}
}
