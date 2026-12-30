package com.urntt.versionextra.client.assets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Checks when the player is asked, that files are kept, and what the game gets of them. */
class NewerAssetsTest {
	private static final int TIMEOUT_MILLIS = 20_000;
	private static final ResourceLocation SOUNDS = new ResourceLocation("version-extra", "sounds.json");
	private static final ResourceLocation SOUND = new ResourceLocation("version-extra", "sounds/item/shield/block1.ogg");
	private static final ResourceLocation MUSIC = new ResourceLocation("version-extra", "sounds/records/pigstep.ogg");
	private static final ResourceLocation TEXTURE = new ResourceLocation("version-extra", "textures/block/campfire_fire.png");
	/** What says how that texture moves, which is the mod's own. */
	private static final ResourceLocation ANIMATION = new ResourceLocation("version-extra", "textures/block/campfire_fire.png.mcmeta");

	@TempDir
	Path directory;
	private FakeMojang mojang;

	@BeforeEach
	void startServer() throws IOException {
		this.mojang = new FakeMojang();
	}

	@AfterEach
	void stopServer() {
		this.mojang.close();
	}

	/** What the mod creates when the game starts; twice with the same folder is like starting it again. */
	private NewerAssets start(final Path installed) {
		NewerFiles files = this.mojang.files();
		NewerAssets assets = new NewerAssets(files, new NewerFileStore(this.directory, files.minecraftVersion()),
				new LocalMinecraft(files.minecraftVersion(), installed.resolve("assets"), Collections.singletonList(installed)),
				this.mojang.client());
		assets.findLocally();
		return assets;
	}

	private NewerAssets start() {
		return this.start(this.directory.resolve("nothing"));
	}

	private static Download download(final NewerAssets assets) throws InterruptedException {
		Download download = assets.startDownload();
		long deadline = System.currentTimeMillis() + TIMEOUT_MILLIS;
		while (!download.isOver()) {
			assertTrue(System.currentTimeMillis() < deadline, "the download should be over");
			Thread.sleep(5);
		}
		return download;
	}

	@Test
	void missingFilesAskOncePerStart() {
		NewerAssets assets = this.start();
		assertEquals(3, assets.missing().size());
		assertTrue(assets.shouldAsk());
		assets.setAsked(true);
		assertFalse(assets.shouldAsk(), "a player who puts it off should not be asked again");
		assertTrue(this.start().shouldAsk(), "until the game starts again");
	}

	@Test
	void theAnswerIsKept() {
		this.start().allow(false);
		assertFalse(this.start().shouldAsk());
		assertFalse(this.start().isAllowed());
		this.start().allow(true);
		assertTrue(this.start().shouldAsk());
		assertTrue(this.start().isAllowed());
	}

	@Test
	void anUnreadableAnswerCountsAsNone() throws IOException {
		this.start().allow(false);
		for (String broken : new String[] {"", "{", "[]", "{}", "{\"download\": null}"}) {
			Files.write(this.directory.resolve("newer-assets/download.json"), broken.getBytes(StandardCharsets.UTF_8));
			assertTrue(this.start().shouldAsk(), broken);
			assertFalse(this.start().isAllowed(), broken);
		}
	}

	@Test
	void downloadedFilesAreKept() throws IOException, InterruptedException {
		NewerAssets assets = this.start();
		Download download = download(assets);
		assertNull(download.error());
		assertEquals(3, download.done());
		assertEquals(3, download.total());
		assertTrue(assets.missing().isEmpty());
		assertArrayEquals(FakeMojang.TEXTURE, Files.readAllBytes(
				this.directory.resolve("newer-assets/26.4.1/textures/block/campfire_fire.png")));
		int requests = this.mojang.requests.size();
		assertTrue(this.start().missing().isEmpty());
		assertEquals(requests, this.mojang.requests.size(), "nothing should be downloaded again");
	}

	@Test
	void damagedFilesAreMissing() throws IOException, InterruptedException {
		download(this.start());
		Files.write(this.directory.resolve("newer-assets/26.4.1/sounds/item/shield/block1.ogg"), new byte[] {1});
		assertEquals("[sounds/item/shield/block1.ogg]", this.start().missing().toString());
	}

	@Test
	void aFailedDownloadGoesOnWithTheRest() throws InterruptedException {
		NewerAssets assets = this.start();
		this.mojang.status = 503;
		Download failed = download(assets);
		assertNotNull(failed.error());
		assertEquals(3, assets.missing().size());
		this.mojang.status = 0;
		assertNull(download(assets).error());
		assertTrue(assets.missing().isEmpty());
	}

	@Test
	void anInstalledReleaseMakesTheDownloadNeedless() throws IOException {
		Path installed = this.directory.resolve("installed");
		for (byte[] sound : new byte[][] {FakeMojang.FIRST_SOUND, FakeMojang.SECOND_SOUND}) {
			String hash = Hashes.sha1(sound);
			Files.createDirectories(installed.resolve("assets/objects/" + hash.substring(0, 2)));
			Files.write(installed.resolve("assets/objects/" + hash.substring(0, 2) + "/" + hash), sound);
		}
		Files.createDirectories(installed.resolve("versions/26.4.1"));
		Files.write(installed.resolve("versions/26.4.1/26.4.1.jar"), this.mojang.jar);
		NewerAssets assets = this.start(installed);
		assertTrue(assets.missing().isEmpty());
		assertFalse(assets.shouldAsk());
		assertTrue(this.mojang.requests.isEmpty());
	}

	/** Half of an event's sounds would mix two versions, so the event only changes with all of them. */
	@Test
	void theGameGetsCompleteEventsOnly() throws IOException, InterruptedException {
		NewerAssetPack without = new NewerAssetPack(this.start());
		assertEquals("{}", read(without, SOUNDS).toString());
		assertFalse(without.resourceExists(TEXTURE));
		assertFalse(without.resourceExists(ANIMATION));

		download(this.start());
		Path sound = this.directory.resolve("newer-assets/26.4.1/sounds/item/shield/block2.ogg");
		byte[] content = Files.readAllBytes(sound);
		Files.delete(sound);
		NewerAssetPack half = new NewerAssetPack(this.start());
		assertEquals("{}", read(half, SOUNDS).toString());
		assertTrue(half.resourceExists(TEXTURE));

		Files.write(sound, content);
		NewerAssetPack complete = new NewerAssetPack(this.start());
		assertEquals("{\"replace\":true,\"category\":\"player\",\"sounds\":[\"item/shield/block1\","
				+ "{\"name\":\"item/shield/block2\",\"volume\":0.7}]}", read(complete, SOUNDS).get(FakeMojang.EVENT).toString());
		assertArrayEquals(FakeMojang.TEXTURE, IOUtils.toByteArray(complete.getInputStream(TEXTURE)));
		assertFalse(complete.resourceExists(new ResourceLocation("minecraft", TEXTURE.getResourcePath())));
		assertTrue(complete.resourceExists(ANIMATION));
		assertEquals("{\"animation\":{\"frametime\":2}}", read(complete, ANIMATION).toString());
		assertFalse(complete.resourceExists(new ResourceLocation("version-extra", "textures/block/campfire_log_lit.png.mcmeta")));
	}

	/** Nobody is asked about music, and only a jukebox makes the mod get it. */
	@Test
	void musicComesOnItsOwn() throws IOException, InterruptedException {
		NewerAssets assets = this.start();
		NewerFile music = assets.files().music(FakeMojang.SONG);
		assertFalse(assets.missing().contains(music));
		download(assets);
		assertFalse(assets.has(music));
		NewerAssetPack pack = new NewerAssetPack(assets);
		assertTrue(pack.resourceExists(MUSIC), "the game leaves out sounds without a file");
		try (InputStream stream = pack.getInputStream(MUSIC)) {
			assertThrows(FileNotFoundException.class, stream::read, "the sound engine would look for the end of an empty file for ever");
		}
		assertFalse(pack.resourceExists(new ResourceLocation("minecraft", MUSIC.getResourcePath())));
		assertFalse(pack.resourceExists(new ResourceLocation("version-extra", "sounds/records/cat.ogg")));

		assertEquals(NewerAssets.Search.FOUND, assets.search(music));
		assertArrayEquals(FakeMojang.MUSIC, IOUtils.toByteArray(pack.getInputStream(MUSIC)));
		NewerAssets later = this.start();
		assertTrue(later.has(later.files().music(FakeMojang.SONG)), "it should be there after the next start");
	}

	@Test
	void musicIsNotDownloadedForThoseWhoDeclined() {
		this.start().allow(false);
		NewerAssets assets = this.start();
		assertEquals(NewerAssets.Search.DECLINED, assets.search(assets.files().music(FakeMojang.SONG)));
		assertTrue(this.mojang.requests.isEmpty());
		assets.allow(true);
		this.mojang.status = 503;
		assertEquals(NewerAssets.Search.FAILED, assets.search(assets.files().music(FakeMojang.SONG)));
		assertFalse(assets.has(assets.files().music(FakeMojang.SONG)));
		this.mojang.status = 0;
		this.mojang.damaged = true;
		assertEquals(NewerAssets.Search.FAILED, assets.search(assets.files().music(FakeMojang.SONG)));
	}

	/** Those who have the newer release need no download, so it does not matter what they answered. */
	@Test
	void installedMusicIsTaken() throws IOException {
		this.start().allow(false);
		Path installed = this.directory.resolve("installed");
		String hash = Hashes.sha1(FakeMojang.MUSIC);
		Files.createDirectories(installed.resolve("assets/objects/" + hash.substring(0, 2)));
		Files.write(installed.resolve("assets/objects/" + hash.substring(0, 2) + "/" + hash), FakeMojang.MUSIC);
		NewerAssets assets = this.start(installed);
		assertEquals(NewerAssets.Search.FOUND, assets.search(assets.files().music(FakeMojang.SONG)));
		assertTrue(this.mojang.requests.isEmpty());
	}

	/** The game interrupts the thread that reads its sounds whenever there is another one to play. */
	@Test
	void anInterruptDoesNotStopTheReading() throws IOException, InterruptedException {
		download(this.start());
		NewerAssetPack pack = new NewerAssetPack(this.start());
		for (ResourceLocation location : new ResourceLocation[] {SOUND, TEXTURE}) {
			byte[] expected = location == SOUND ? FakeMojang.FIRST_SOUND : FakeMojang.TEXTURE;
			Thread.currentThread().interrupt();
			try (InputStream stream = pack.getInputStream(location)) {
				assertArrayEquals(expected, IOUtils.toByteArray(stream), location.toString());
			} finally {
				assertTrue(Thread.interrupted(), "the interrupt is not for the file, so it should stay");
			}
		}
	}

	private static JsonObject read(final NewerAssetPack pack, final ResourceLocation location) throws IOException {
		return new JsonParser().parse(IOUtils.toString(pack.getInputStream(location), StandardCharsets.UTF_8)).getAsJsonObject();
	}
}
