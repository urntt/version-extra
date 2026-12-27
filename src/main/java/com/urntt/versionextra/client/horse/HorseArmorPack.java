package com.urntt.versionextra.client.horse;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.horse.HorseArmor;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.util.ResourceLocation;

/**
 * Makes the textures of newer horse armor out of that of diamond horse armor. The newer game's fit another model of a horse
 * than that of 1.8.9.
 */
public final class HorseArmorPack implements IResourcePack {
	private static final ResourceLocation DIAMOND = new ResourceLocation("textures/entity/horse/armor/horse_armor_diamond.png");
	/** From the darkest to the lightest. */
	static final int[] NETHERITE = {0x1C1719, 0x2A2326, 0x393134, 0x494044, 0x5A5055, 0x6E6368, 0x85797F};
	static final int[] COPPER = {0x4E2318, 0x6B2E1C, 0x8A4029, 0xAB5A3C, 0xC56F4E, 0xDD8A66, 0xF2AC8D};
	private static final int ALPHA_MASK = 0xFF000000;
	private static final int CHANNEL_MASK = 0xFF;
	private static final Map<ResourceLocation, int[]> COLORS = new HashMap<>();

	static {
		COLORS.put(new ResourceLocation(HorseArmor.NETHERITE.texture()), NETHERITE);
		COLORS.put(new ResourceLocation(HorseArmor.COPPER.texture()), COPPER);
	}

	private final Minecraft client;

	public HorseArmorPack(final Minecraft client) {
		this.client = client;
	}

	@Override
	public InputStream getInputStream(final ResourceLocation location) throws IOException {
		int[] colors = COLORS.get(location);
		if (colors == null) {
			throw new FileNotFoundException(location.toString());
		}
		try (InputStream input = this.client.getResourceManager().getResource(DIAMOND).getInputStream()) {
			ByteArrayOutputStream output = new ByteArrayOutputStream();
			ImageIO.write(recolor(TextureUtil.readBufferedImage(input), colors), "png", output);
			return new ByteArrayInputStream(output.toByteArray());
		}
	}

	private static BufferedImage recolor(final BufferedImage diamond, final int[] colors) {
		BufferedImage recolored = new BufferedImage(diamond.getWidth(), diamond.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int x = 0; x < diamond.getWidth(); x++) {
			for (int y = 0; y < diamond.getHeight(); y++) {
				recolored.setRGB(x, y, recolor(diamond.getRGB(x, y), colors));
			}
		}
		return recolored;
	}

	/** Diamond is blue and green; leather and buckles, which have more red, stay. */
	static int recolor(final int color, final int[] colors) {
		int red = color >> 16 & CHANNEL_MASK;
		int green = color >> 8 & CHANNEL_MASK;
		int blue = color & CHANNEL_MASK;
		if (red >= green || red >= blue) {
			return color;
		}
		int brightness = (red + green + blue) / 3;
		return color & ALPHA_MASK | colors[brightness * colors.length / (CHANNEL_MASK + 1)];
	}

	@Override
	public boolean resourceExists(final ResourceLocation location) {
		return COLORS.containsKey(location);
	}

	@Override
	public Set<String> getResourceDomains() {
		return Collections.singleton(VersionExtraMod.MOD_ID);
	}

	@Override
	public <T extends IMetadataSection> T getPackMetadata(final IMetadataSerializer serializer, final String section) {
		return null;
	}

	@Override
	public BufferedImage getPackImage() {
		return null;
	}

	@Override
	public String getPackName() {
		return "version-extra: horse armor";
	}
}
