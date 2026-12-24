package com.urntt.versionextra.client.trim;

import com.urntt.versionextra.VersionExtraMod;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;

/**
 * Colors the gray pictures of the trims: each gray level of a base palette stands for a color of the material's
 * ({@code PalettedTextureSource}).
 */
final class TrimPictures {
	private static final String BASE_PALETTE = "palettes/trim_base";
	private static final String PALETTES = "palettes/trim/";
	private static final int ALPHA_BITS = 24;
	private static final int OPAQUE = 0xFF;
	private static final int COLOR_MASK = 0xFFFFFF;

	private TrimPictures() {
	}

	/** The picture {@code name} in the colors {@code palette}. */
	static BufferedImage read(final IResourceManager manager, final String name, final String palette) throws IOException {
		return color(read(manager, name), read(manager, BASE_PALETTE), read(manager, PALETTES + palette));
	}

	private static BufferedImage read(final IResourceManager manager, final String name) throws IOException {
		try (InputStream input = manager.getResource(new ResourceLocation(VersionExtraMod.MOD_ID, "textures/" + name + ".png")).getInputStream()) {
			return TextureUtil.readBufferedImage(input);
		}
	}

	static BufferedImage color(final BufferedImage gray, final BufferedImage base, final BufferedImage palette) {
		Map<Integer, Integer> colors = new HashMap<>();
		for (int x = 0; x < Math.min(base.getWidth(), palette.getWidth()); x++) {
			if (base.getRGB(x, 0) >>> ALPHA_BITS != 0) {
				colors.put(base.getRGB(x, 0) & COLOR_MASK, palette.getRGB(x, 0));
			}
		}
		BufferedImage colored = new BufferedImage(gray.getWidth(), gray.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int x = 0; x < gray.getWidth(); x++) {
			for (int y = 0; y < gray.getHeight(); y++) {
				int pixel = gray.getRGB(x, y);
				Integer color = colors.get(pixel & COLOR_MASK);
				int alpha = pixel >>> ALPHA_BITS;
				colored.setRGB(x, y, alpha == 0 || color == null ? pixel
						: (color >>> ALPHA_BITS) * alpha / OPAQUE << ALPHA_BITS | color & COLOR_MASK);
			}
		}
		return colored;
	}
}
