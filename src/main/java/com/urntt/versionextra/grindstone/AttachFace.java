package com.urntt.versionextra.grindstone;

import java.util.Locale;
import net.minecraft.util.IStringSerializable;

/** What a grindstone is attached to. The order is stored in worlds. */
public enum AttachFace implements IStringSerializable {
	FLOOR,
	WALL,
	CEILING;

	@Override
	public String getName() {
		return this.name().toLowerCase(Locale.ROOT);
	}
}
