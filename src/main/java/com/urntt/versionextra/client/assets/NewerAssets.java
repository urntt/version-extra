package com.urntt.versionextra.client.assets;

import com.urntt.versionextra.VersionExtraMod;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The sounds and textures of the newer Minecraft release that the mod's content uses. They come from the player's own copy
 * of that release or, once the player allows it, from Mojang's servers. While a file is missing, the mod plays or shows
 * one of its own instead, which its jar has under the same name.
 */
public final class NewerAssets {
	/** How a search for one file ended. */
	enum Search {
		FOUND, DECLINED, FAILED
	}

	private static final Logger LOGGER = LogManager.getLogger(VersionExtraMod.MOD_ID);

	private final NewerFiles files;
	private final NewerFileStore store;
	private final LocalMinecraft local;
	private final MojangServer server;
	/** Whether the player was asked since the game started, so that one who puts it off is not asked all the time. */
	private boolean asked;
	private Download download;

	NewerAssets(final NewerFiles files, final NewerFileStore store, final LocalMinecraft local, final MojangServer server) {
		this.files = files;
		this.store = store;
		this.local = local;
		this.server = server;
	}

	/** Reads the files from the folder, and copies those it lacks from the player's own copy of the newer release. */
	void findLocally() {
		int found = 0;
		for (NewerFile file : this.files.all()) {
			if (this.store.lookUp(file)) {
				continue;
			}
			Optional<byte[]> content = this.local.find(file);
			if (content.isPresent()) {
				try {
					this.store.save(file, content.get());
					found++;
				} catch (IOException e) {
					LOGGER.warn("Could not copy {}", file, e);
				}
			}
		}
		for (NewerFile piece : this.files.allMusic()) {
			this.store.lookUp(piece);
		}
		LOGGER.info("Took {} sounds and textures from the installed Minecraft {}, {} of {} are missing", found,
				this.files.minecraftVersion(), this.missing().size(), this.files.all().size());
	}

	NewerFiles files() {
		return this.files;
	}

	boolean has(final NewerFile file) {
		return this.store.has(file);
	}

	InputStream open(final NewerFile file) throws IOException {
		return this.store.open(file);
	}

	/** The picture in a file that is there, in a form that Java 8 shows as the newer game does. */
	byte[] readTexture(final NewerFile file) throws IOException {
		try (InputStream stream = this.open(file)) {
			return GrayTextures.convert(IOUtils.toByteArray(stream));
		}
	}

	Path pathOf(final NewerFile file) {
		return this.store.pathOf(file);
	}

	/** Gets {@code file} from the installed copy, or else from Mojang's server unless the player declined that. This may take a while. */
	Search search(final NewerFile file) {
		try {
			Optional<byte[]> content = this.local.find(file);
			if (!content.isPresent() && !this.store.downloadChoice().orElse(true)) {
				return Search.DECLINED;
			}
			this.store.save(file, content.isPresent() ? content.get() : this.server.download(Collections.singletonList(file)).get(file));
			return Search.FOUND;
		} catch (IOException e) {
			LOGGER.warn("Could not get {}", file, e);
			return Search.FAILED;
		}
	}

	/** The files that are neither in the folder nor in an installed copy of the newer release. */
	List<NewerFile> missing() {
		List<NewerFile> missing = new ArrayList<>();
		for (NewerFile file : this.files.all()) {
			if (!this.store.has(file)) {
				missing.add(file);
			}
		}
		return missing;
	}

	/** Whether the player should now see the screen about the files: some are missing, and downloads are not declined. */
	boolean shouldAsk() {
		return !this.asked && !this.missing().isEmpty() && this.store.downloadChoice().orElse(true);
	}

	/** Whether the player has allowed downloads, for the author's other mods too. */
	boolean isAllowed() {
		return this.store.downloadChoice().orElse(false);
	}

	void setAsked(final boolean asked) {
		this.asked = asked;
	}

	void allow(final boolean allowed) {
		this.store.setDownloadChoice(allowed);
	}

	/** Starts to download the missing files, or returns the download that is running. */
	Download startDownload() {
		if (this.download == null || this.download.isOver()) {
			this.download = Download.start(MojangServer.group(this.missing()), files -> {
				for (Map.Entry<NewerFile, byte[]> file : this.server.download(files).entrySet()) {
					this.store.save(file.getKey(), file.getValue());
				}
			});
		}
		return this.download;
	}
}
