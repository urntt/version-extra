package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.client.assets.NewerAssetsAccess;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.audio.SoundEventAccessorComposite;
import net.minecraft.util.ResourceLocation;

/**
 * Checks what the game does with the newer release's textures and sounds. Downloads them from Mojang's servers if this
 * computer lacks them. The other tests see the mod's own.
 */
final class VersionExtraAssetsGameTest implements ClientGameTest {
	private static final int DOWNLOAD_ATTEMPTS = 3;
	/** Enough picks to see every sound of an event. */
	private static final int PICKS = 500;

	@Override
	public void run(final ClientGameTestContext context) {
		checkTextures(context);
		download(context);
		context.runOnClient(client -> client.refreshResources());
		checkTextures(context);
		Map<String, List<String>> events = context.computeOnClient(client -> NewerAssetsAccess.soundEvents());
		checkEvents(context, events);
		Set<String> sounds = new TreeSet<>();
		events.values().forEach(sounds::addAll);
		SoundEngine.checkFiles(sounds);
		checkMissingMusic(context);
		SoundEngine.checkRush(context, events.keySet(), sounds);
	}

	/** Commands can play the music of a disc that nobody has put into a jukebox yet. */
	private static void checkMissingMusic(final ClientGameTestContext context) {
		context.runOnClient(client -> NewerAssetsAccess.replaceMusic("otherside", "0000000000000000000000000000000000000000", 1));
		SoundEngine.checkMissing("sounds/records/otherside.ogg");
		context.runOnClient(client -> NewerAssetsAccess.restoreMusic());
	}

	private static void checkTextures(final ClientGameTestContext context) {
		List<String> missing = context.computeOnClient(MissingTextures::onAtlas);
		check(missing.isEmpty(), "the game should be able to show these textures: " + missing);
	}

	private static void download(final ClientGameTestContext context) {
		for (int attempt = 1; !context.computeOnClient(client -> NewerAssetsAccess.missing()).isEmpty(); attempt++) {
			check(attempt <= DOWNLOAD_ATTEMPTS, "the download should work, see the log for the reason");
			context.runOnClient(client -> NewerAssetsAccess.startDownload());
			context.waitFor("the download", client -> NewerAssetsAccess.isDownloadOver());
		}
	}

	/** Every event chooses from the newer release's sounds and from no others. */
	private static void checkEvents(final ClientGameTestContext context, final Map<String, List<String>> events) {
		events.forEach((event, files) -> {
			Set<String> expected = new TreeSet<>();
			files.forEach(file -> expected.add(VersionExtraMod.MOD_ID + ":" + file));
			Set<String> actual = context.computeOnClient(client -> {
				SoundEventAccessorComposite sound = client.getSoundHandler().getSound(new ResourceLocation(VersionExtraMod.MOD_ID, event));
				Set<String> names = new TreeSet<>();
				for (int i = 0; i < PICKS; i++) {
					names.add(sound.cloneEntry().getSoundPoolEntryLocation().toString());
				}
				return names;
			});
			check(!expected.isEmpty() && actual.equals(expected), event + " should play " + expected + ", not " + actual);
		});
		LOGGER.info("{} events play the newer release's sounds", events.size());
	}
}
