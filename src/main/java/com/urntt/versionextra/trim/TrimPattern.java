package com.urntt.versionextra.trim;

import com.urntt.versionextra.VersionExtraMod;
import java.util.Locale;

/** The pattern of an armor trim, in the order of the newer game's creative tabs. */
public enum TrimPattern {
	SENTRY,
	VEX,
	WILD,
	COAST,
	DUNE,
	WAYFINDER,
	RAISER,
	SHAPER,
	HOST,
	WARD,
	SILENCE,
	TIDE,
	SNOUT,
	RIB,
	EYE,
	SPIRE,
	FLOW,
	BOLT;

	/** The name in data and files. */
	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	/** The name of the item that holds the pattern. */
	public String template() {
		return this.id() + "_armor_trim_smithing_template";
	}

	/** The pattern is called like its template. */
	public String nameKey() {
		return "item." + VersionExtraMod.MOD_ID + "." + this.template() + ".name";
	}

	/** The pattern with the name {@code id}, or {@code null}. */
	static TrimPattern of(final String id) {
		for (TrimPattern pattern : values()) {
			if (pattern.id().equals(id)) {
				return pattern;
			}
		}
		return null;
	}
}
