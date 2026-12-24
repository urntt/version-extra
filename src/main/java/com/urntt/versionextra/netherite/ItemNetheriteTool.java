package com.urntt.versionextra.netherite;

import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemPickaxe;

/** The tools whose classes the game keeps for itself. */
public final class ItemNetheriteTool {
	private ItemNetheriteTool() {
	}

	/** The netherite axe. */
	public static final class Axe extends ItemAxe {
		public Axe() {
			super(Netherite.TOOLS);
		}
	}

	/** The netherite pickaxe. */
	public static final class Pickaxe extends ItemPickaxe {
		public Pickaxe() {
			super(Netherite.TOOLS);
		}
	}
}
