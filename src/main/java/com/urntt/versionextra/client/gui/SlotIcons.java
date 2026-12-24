package com.urntt.versionextra.client.gui;

import java.util.Collections;
import java.util.List;
import net.minecraft.util.ResourceLocation;

/** The pictures that an empty slot shows one after the other ({@code CyclingSlotBackground}). */
final class SlotIcons {
	private static final int TICKS_EACH = 30;
	private static final float FADING_TICKS = 4.0F;

	private List<ResourceLocation> icons = Collections.emptyList();
	private int ticks;
	private int index;

	/** Called in every tick with what the slot shows in it. */
	void tick(final List<ResourceLocation> newIcons) {
		if (!this.icons.equals(newIcons)) {
			this.icons = newIcons;
			this.index = 0;
		}
		if (!this.icons.isEmpty() && ++this.ticks % TICKS_EACH == 0) {
			this.index = (this.index + 1) % this.icons.size();
		}
	}

	void draw(final Painter painter, final float partialTicks) {
		if (this.icons.isEmpty()) {
			return;
		}
		float shown = this.icons.size() > 1 && this.ticks >= TICKS_EACH
				? Math.min((this.ticks % TICKS_EACH + partialTicks) / FADING_TICKS, 1.0F) : 1.0F;
		if (shown < 1.0F) {
			painter.draw(this.icons.get((this.index + this.icons.size() - 1) % this.icons.size()), 1.0F - shown);
		}
		painter.draw(this.icons.get(this.index), shown);
	}

	/** Draws a picture into the slot. */
	interface Painter {
		void draw(ResourceLocation picture, float alpha);
	}
}
