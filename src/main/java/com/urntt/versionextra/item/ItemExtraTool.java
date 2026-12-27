package com.urntt.versionextra.item;

import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemPickaxe;

/** The tools whose classes the game keeps for itself. */
public final class ItemExtraTool {
	private ItemExtraTool() {
	}

	/** An axe. */
	public static final class Axe extends ItemAxe {
		public Axe(final ToolMaterial material) {
			super(material);
		}
	}

	/** A pickaxe. */
	public static final class Pickaxe extends ItemPickaxe {
		public Pickaxe(final ToolMaterial material) {
			super(material);
		}
	}
}
