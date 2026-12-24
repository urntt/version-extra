package com.urntt.versionextra.client.netherite;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.netherite.ItemNetheriteHorseArmor;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.Set;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.util.ResourceLocation;

/**
 * Makes the texture of netherite horse armor out of that of diamond horse armor. The newer game's fits another model of a
 * horse than that of 1.8.9.
 */
public final class HorseArmorPack implements IResourcePack {
	private static final ResourceLocation NETHERITE = new ResourceLocation(ItemNetheriteHorseArmor.TEXTURE);
	private static final ResourceLocation DIAMOND = new ResourceLocation("textures/entity/horse/armor/horse_armor_diamond.png");
	/** From the darkest to the lightest. */
	private static final int[] COLORS = {0x1C1719, 0x2A2326, 0x393134, 0x494044, 0x5A5055, 0x6E6368, 0x85797F};
	private static final int ALPHA_MASK = 0xFF000000;
	private static final int CHANNEL_MASK = 0xFF;

	private final Minecraft client;

	public HorseArmorPack(final Minecraft client) {
		this.client = client;
	}

	@Override
	public InputStream getInputStream(final ResourceLocation location) throws IOException {
		if (!this.resourceExists(location)) {
			throw new FileNotFoundException(location.toString());
		}
		try (InputStream input = this.client.getResourceManager().getResource(DIAMOND).getInputStream()) {
			ByteArrayOutputStream output = new ByteArrayOutputStream();
			ImageIO.write(recolor(TextureUtil.readBufferedImage(input)), "png", output);
			return new ByteArrayInputStream(output.toByteArray());
		}
	}

	private static BufferedImage recolor(final BufferedImage diamond) {
		BufferedImage netherite = new BufferedImage(diamond.getWidth(), diamond.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int x = 0; x < diamond.getWidth(); x++) {
			for (int y = 0; y < diamond.getHeight(); y++) {
				netherite.setRGB(x, y, recolor(diamond.getRGB(x, y)));
			}
		}
		return netherite;
	}

	/** Diamond is blue and green; leather and buckles, which have more red, stay. */
	static int recolor(final int color) {
		int red = color >> 16 & CHANNEL_MASK;
		int green = color >> 8 & CHANNEL_MASK;
		int blue = color & CHANNEL_MASK;
		if (red >= green || red >= blue) {
			return color;
		}
		int brightness = (red + green + blue) / 3;
		return color & ALPHA_MASK | COLORS[brightness * COLORS.length / (CHANNEL_MASK + 1)];
	}

	@Override
	public boolean resourceExists(final ResourceLocation location) {
		return location.equals(NETHERITE);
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
		return "version-extra: netherite horse armor";
	}
}
