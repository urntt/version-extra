package com.urntt.versionextra.client.translated;

import net.minecraft.item.ItemStack;

/** Added to every stack of items: remembers what {@link OriginalItems} found out about it. */
public interface ShownStack {
	/** What the stack is to be shown as, or the stack itself. */
	ItemStack versionextra$shown();
}
