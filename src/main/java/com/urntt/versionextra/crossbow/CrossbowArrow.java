package com.urntt.versionextra.crossbow;

/** An arrow, which a crossbow may have shot. */
public interface CrossbowArrow {
	/** Called on the server before it flies. It goes on after hitting as many entities as {@code piercing} says. */
	void versionextra$shootFromCrossbow(int piercing);

	/** How many entities do not stop it, on both sides. */
	int versionextra$piercing();
}
