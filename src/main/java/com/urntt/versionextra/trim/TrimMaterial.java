package com.urntt.versionextra.trim;

import com.urntt.versionextra.VersionExtraMod;
import java.util.Locale;

/** What an armor trim is made of, with the color of its name. The order is that of the newer game's creative tabs. */
public enum TrimMaterial {
	QUARTZ(0xE3D4C4),
	IRON(0xECECEC),
	NETHERITE(0x625859),
	REDSTONE(0x971607),
	COPPER(0xB4684D),
	GOLD(0xDEB12D),
	EMERALD(0x11A036),
	DIAMOND(0x6EECD2),
	LAPIS(0x416E97),
	AMETHYST(0x9A5CC6),
	RESIN(0xFC7812);

	private final int color;

	TrimMaterial(final int color) {
		this.color = color;
	}

	/** The name in data and files. */
	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public String nameKey() {
		return "trim_material." + VersionExtraMod.MOD_ID + "." + this.id();
	}

	/** The color of the texts about the trim. */
	public int color() {
		return this.color;
	}

	/** The material with the name {@code id}, or {@code null}. */
	static TrimMaterial of(final String id) {
		for (TrimMaterial material : values()) {
			if (material.id().equals(id)) {
				return material;
			}
		}
		return null;
	}
}
