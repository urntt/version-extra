package com.urntt.versionextra.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;

/** Checks which pictures an empty slot shows at which time, as {@code CyclingSlotBackground} does. */
final class SlotIconsTest {
	private static final List<ResourceLocation> ICONS = Arrays.asList(new ResourceLocation("a"), new ResourceLocation("b"), new ResourceLocation("c"));

	private final SlotIcons icons = new SlotIcons();

	private String drawn(final float partialTicks) {
		StringBuilder drawn = new StringBuilder();
		this.icons.draw((picture, alpha) -> drawn.append(picture.getResourcePath()).append(alpha).append(' '), partialTicks);
		return drawn.toString();
	}

	private void tick(final List<ResourceLocation> shown, final int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			this.icons.tick(shown);
		}
	}

	@Test
	void aPictureStaysForThirtyTicks() {
		this.tick(ICONS, 29);
		assertEquals("a1.0 ", this.drawn(0.5F));
		this.tick(ICONS, 10);
		assertEquals("b1.0 ", this.drawn(0.0F));
		this.tick(ICONS, 30);
		assertEquals("c1.0 ", this.drawn(0.0F));
		this.tick(ICONS, 30);
		assertEquals("a1.0 ", this.drawn(0.0F));
	}

	@Test
	void theNextPictureComesWithinFourTicks() {
		this.tick(ICONS, 30);
		assertEquals("a1.0 b0.0 ", this.drawn(0.0F));
		this.tick(ICONS, 1);
		assertEquals("a0.625 b0.375 ", this.drawn(0.5F));
		this.tick(ICONS, 3);
		assertEquals("b1.0 ", this.drawn(0.0F));
	}

	@Test
	void otherPicturesStartWithTheFirst() {
		this.tick(ICONS, 40);
		this.tick(Collections.singletonList(new ResourceLocation("d")), 1);
		assertEquals("d1.0 ", this.drawn(0.0F));
		this.tick(Collections.emptyList(), 1);
		assertEquals("", this.drawn(0.0F));
	}
}
