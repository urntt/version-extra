package com.urntt.versionextra.client.assets;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.versionextra.VersionExtraMod;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.util.ResourceLocation;

/**
 * Gives the game the files of the newer release that are there, over the mod's own of the same name and under those of
 * the player's resource packs. A sound event of the mod only changes to the newer sounds when all of them are there.
 */
final class NewerAssetPack implements IResourcePack {
	/**
	 * Stands in for a file that is missing. It only says so to whoever reads it: the game's sound engine gives up then,
	 * but would look for the end of an empty file for ever.
	 */
	private static final class MissingFile extends InputStream {
		private final ResourceLocation location;

		private MissingFile(final ResourceLocation location) {
			this.location = location;
		}

		@Override
		public int read() throws IOException {
			throw new FileNotFoundException(this.location.toString());
		}
	}

	private static final String SOUNDS = "sounds.json";
	private static final String TEXTURE_SUFFIX = ".png";
	/** The end of the name of the file beside a texture that says how it moves. */
	private static final String ANIMATION_SUFFIX = ".mcmeta";
	private static final String OWN = "/assets/version-extra/";
	private static final String OWN_SOUNDS = OWN + SOUNDS;

	private final NewerAssets assets;
	private final Map<String, NewerFile> files;

	NewerAssetPack(final NewerAssets assets) {
		this.assets = assets;
		Map<String, NewerFile> byPath = new HashMap<>();
		for (NewerFile file : assets.files().all()) {
			byPath.put(file.path(), file);
		}
		this.files = Collections.unmodifiableMap(byPath);
	}

	@Override
	public InputStream getInputStream(final ResourceLocation location) throws IOException {
		if (this.isSounds(location)) {
			return new ByteArrayInputStream(this.sounds().toString().getBytes(StandardCharsets.UTF_8));
		}
		if (this.isAnimation(location)) {
			return NewerAssetPack.class.getResourceAsStream(OWN + location.getResourcePath());
		}
		NewerFile piece = this.music(location);
		if (piece != null) {
			return this.assets.has(piece) ? this.assets.open(piece) : new MissingFile(location);
		}
		NewerFile file = this.file(location);
		if (file == null) {
			throw new FileNotFoundException(location.toString());
		}
		return location.getResourcePath().endsWith(TEXTURE_SUFFIX) ? new ByteArrayInputStream(this.assets.readTexture(file)) : this.assets.open(file);
	}

	@Override
	public boolean resourceExists(final ResourceLocation location) {
		return this.isSounds(location) || this.isAnimation(location) || this.file(location) != null || this.music(location) != null;
	}

	/**
	 * The music of a disc, or {@code null}. It counts as there even if it is not: when the game loads its sounds, it leaves
	 * out those that are missing, but the mod may get a piece at any time ({@link DiscMusic}), and only then plays it.
	 */
	private NewerFile music(final ResourceLocation location) {
		return location.getResourceDomain().equals(VersionExtraMod.MOD_ID) ? this.assets.files().musicAt(location.getResourcePath()) : null;
	}

	/**
	 * Whether {@code location} says how a texture that is there moves. The game only takes this from the pack of the texture
	 * or from one above it. The mod's own drawings have as many pictures below each other as the newer textures.
	 */
	private boolean isAnimation(final ResourceLocation location) {
		String path = location.getResourcePath();
		return path.endsWith(ANIMATION_SUFFIX)
				&& this.file(new ResourceLocation(location.getResourceDomain(), path.substring(0, path.length() - ANIMATION_SUFFIX.length()))) != null
				&& NewerAssetPack.class.getResource(OWN + path) != null;
	}

	private boolean isSounds(final ResourceLocation location) {
		return location.getResourceDomain().equals(VersionExtraMod.MOD_ID) && location.getResourcePath().equals(SOUNDS);
	}

	/** The file at {@code location} if it is there, or {@code null}. */
	private NewerFile file(final ResourceLocation location) {
		NewerFile file = location.getResourceDomain().equals(VersionExtraMod.MOD_ID) ? this.files.get(location.getResourcePath()) : null;
		return file != null && this.assets.has(file) ? file : null;
	}

	/** Replaces the mod's own sounds of every event whose newer sounds are all there. */
	private JsonObject sounds() throws IOException {
		JsonObject own;
		try (Reader reader = new InputStreamReader(NewerAssetPack.class.getResourceAsStream(OWN_SOUNDS), StandardCharsets.UTF_8)) {
			own = new JsonParser().parse(reader).getAsJsonObject();
		}
		JsonObject events = new JsonObject();
		for (Map.Entry<String, JsonArray> event : this.assets.files().soundEvents().entrySet()) {
			boolean complete = true;
			for (NewerFile file : this.assets.files().filesOf(event.getKey())) {
				complete &= this.assets.has(file);
			}
			if (complete) {
				// 1.8.9 lists the volume slider of a sound here; the newer release's code chooses it.
				JsonElement category = own.getAsJsonObject(event.getKey()).get("category");
				JsonObject replaced = new JsonObject();
				replaced.addProperty("replace", true);
				replaced.add("category", category);
				replaced.add("sounds", event.getValue());
				events.add(event.getKey(), replaced);
			}
		}
		return events;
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
		return "version-extra: sounds and textures of Minecraft " + this.assets.files().minecraftVersion();
	}
}
