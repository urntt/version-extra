package com.urntt.versionextra.client.shield;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.tileentity.TileEntityBanner.EnumBannerPattern;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;

/**
 * A pattern on a shield. Without the newer game's texture, it is that of 1.8.9's banner, made smaller by the shield's front,
 * which is about as wide but a lot less high.
 */
final class PatternSprite extends TextureAtlasSprite {
	/** The size of the textures, and where in them the cloth of a banner and the front of a shield are. */
	private static final int SIZE = 64;
	private static final int CLOTH_LEFT = 1;
	private static final int CLOTH_TOP = 1;
	private static final int CLOTH_WIDTH = 20;
	private static final int CLOTH_HEIGHT = 40;
	/** The wooden edge of the shield stays free. */
	private static final int FRONT_LEFT = 2;
	private static final int FRONT_TOP = 2;
	private static final int FRONT_WIDTH = 10;
	private static final int FRONT_HEIGHT = 20;
	private static final int CHANNELS = 4;
	private static final int CHANNEL_BITS = 8;
	private static final int CHANNEL_MASK = 0xFF;

	private final ResourceLocation banner;

	PatternSprite(final ResourceLocation name, final EnumBannerPattern pattern) {
		super(name.toString());
		this.banner = new ResourceLocation("textures/entity/banner/" + pattern.getPatternName() + ".png");
	}

	@Override
	public boolean hasCustomLoader(final IResourceManager manager, final ResourceLocation location) {
		try {
			manager.getResource(new ResourceLocation(location.getResourceDomain(), "textures/" + location.getResourcePath() + ".png"))
					.getInputStream().close();
			return false;
		} catch (IOException e) {
			return true;
		}
	}

	/** Answers with whether the sprite is not to be used. */
	@Override
	public boolean load(final IResourceManager manager, final ResourceLocation location) {
		try (InputStream input = manager.getResource(this.banner).getInputStream()) {
			// The game makes the smaller versions of the texture from this one.
			BufferedImage[] images = new BufferedImage[1 + Minecraft.getMinecraft().gameSettings.mipmapLevels];
			images[0] = shrink(TextureUtil.readBufferedImage(input));
			this.loadSprite(images, null);
			return false;
		} catch (IOException e) {
			LogManager.getLogger("version-extra").warn("Could not read {}", this.banner, e);
			return true;
		}
	}

	private static BufferedImage shrink(final BufferedImage banner) {
		BufferedImage shield = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		double unit = banner.getWidth() / (double) SIZE;
		for (int x = 0; x < FRONT_WIDTH; x++) {
			for (int y = 0; y < FRONT_HEIGHT; y++) {
				shield.setRGB(FRONT_LEFT + x, FRONT_TOP + y, average(banner,
						(CLOTH_LEFT + x * CLOTH_WIDTH / (double) FRONT_WIDTH) * unit, (CLOTH_TOP + y * CLOTH_HEIGHT / (double) FRONT_HEIGHT) * unit,
						CLOTH_WIDTH / (double) FRONT_WIDTH * unit, CLOTH_HEIGHT / (double) FRONT_HEIGHT * unit));
			}
		}
		return shield;
	}

	/** The average color of a part of {@code image}, in which what is transparent does not count. */
	private static int average(final BufferedImage image, final double left, final double top, final double width, final double height) {
		long[] sums = new long[CHANNELS];
		int count = 0;
		for (int x = MathHelper.floor_double(left); x < left + width; x++) {
			for (int y = MathHelper.floor_double(top); y < top + height; y++) {
				int color = image.getRGB(x, y);
				int alpha = color >>> 3 * CHANNEL_BITS;
				for (int channel = 0; channel < CHANNELS - 1; channel++) {
					sums[channel] += (long) (color >> channel * CHANNEL_BITS & CHANNEL_MASK) * alpha;
				}
				sums[CHANNELS - 1] += alpha;
				count++;
			}
		}
		long alpha = sums[CHANNELS - 1];
		if (alpha == 0) {
			return 0;
		}
		int color = (int) (alpha / count) << 3 * CHANNEL_BITS;
		for (int channel = 0; channel < CHANNELS - 1; channel++) {
			color |= (int) (sums[channel] / alpha) << channel * CHANNEL_BITS;
		}
		return color;
	}
}
