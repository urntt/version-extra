package com.urntt.versionextra.client.trim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

class TrimPicturesTest {
	private static BufferedImage picture(final int... colors) {
		BufferedImage picture = new BufferedImage(colors.length, 1, BufferedImage.TYPE_INT_ARGB);
		picture.setRGB(0, 0, colors.length, 1, colors, 0, colors.length);
		return picture;
	}

	@Test
	void everyLevelGetsItsColor() {
		BufferedImage colored = TrimPictures.color(picture(0xFF000000, 0xFFE0E0E0, 0xFF808080), picture(0xFFE0E0E0, 0xFF808080, 0xFF000000),
				picture(0xFFAA0001, 0xFFAA0002, 0xFFAA0003));
		assertEquals(0xFFAA0003, colored.getRGB(0, 0));
		assertEquals(0xFFAA0001, colored.getRGB(1, 0));
		assertEquals(0xFFAA0002, colored.getRGB(2, 0));
	}

	@Test
	void whatIsNotInThePaletteStays() {
		BufferedImage colored = TrimPictures.color(picture(0xFF123456, 0x00808080, 0x80808080), picture(0xFF808080), picture(0xFFAA0002));
		assertEquals(0xFF123456, colored.getRGB(0, 0));
		assertEquals(0, colored.getRGB(1, 0) >>> 24);
		assertEquals(0x80AA0002, colored.getRGB(2, 0));
	}
}
