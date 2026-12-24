package com.urntt.versionextra.client.trim;

import com.urntt.versionextra.VersionExtraMod;
import java.awt.image.BufferedImage;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;

/** The trim on the icon of a piece of armor. */
final class TrimSprite extends TextureAtlasSprite {
	private final String picture;
	private final String palette;

	TrimSprite(final String picture, final String palette) {
		super(VersionExtraMod.MOD_ID + ":" + picture + "_" + palette);
		this.picture = picture;
		this.palette = palette;
	}

	@Override
	public boolean hasCustomLoader(final IResourceManager manager, final ResourceLocation location) {
		return true;
	}

	/** Answers with whether the sprite is not to be used. */
	@Override
	public boolean load(final IResourceManager manager, final ResourceLocation location) {
		try {
			// The game makes the smaller versions of the texture from this one.
			BufferedImage[] images = new BufferedImage[1 + Minecraft.getMinecraft().gameSettings.mipmapLevels];
			images[0] = TrimPictures.read(manager, this.picture, this.palette);
			this.loadSprite(images, null);
			return false;
		} catch (IOException e) {
			LogManager.getLogger(VersionExtraMod.MOD_ID).warn("Could not make {}", location, e);
			return true;
		}
	}
}
