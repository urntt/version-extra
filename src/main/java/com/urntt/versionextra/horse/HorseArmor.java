package com.urntt.versionextra.horse;

import com.urntt.versionextra.VersionExtraMod;

/** The kinds of horse armor that 1.8.9 lacks. Horses tell theirs by numbers, of which vanilla has 1 to 3. */
public enum HorseArmor {
	NETHERITE("netherite", 19, "neo"),
	COPPER("copper", 4, "cuo");

	private static final int VANILLA_KINDS = 4;

	private final String texture;
	private final int points;
	private final String textureName;

	HorseArmor(final String material, final int points, final String textureName) {
		this.texture = VersionExtraMod.MOD_ID + ":textures/entity/horse/armor/horse_armor_" + material + ".png";
		this.points = points;
		this.textureName = textureName;
	}

	/** The number by which horses know it. */
	public int index() {
		return VANILLA_KINDS + this.ordinal();
	}

	public String texture() {
		return this.texture;
	}

	/** What it protects from. */
	public int points() {
		return this.points;
	}

	/** A part of the names that the game gives to the looks of horses. */
	public String textureName() {
		return this.textureName;
	}
}
