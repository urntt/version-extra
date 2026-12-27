package com.urntt.versionextra.ore;

import com.urntt.versionextra.item.ExtraItems;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;

/** What the ores of iron and gold drop, instead of themselves. */
public final class RawOres {
	private RawOres() {
	}

	/** What {@code ore} drops, or {@code null} if that is not different from vanilla. */
	public static Item of(final Block ore) {
		if (ore == Blocks.iron_ore) {
			return ExtraItems.RAW_IRON;
		}
		return ore == Blocks.gold_ore ? ExtraItems.RAW_GOLD : null;
	}
}
