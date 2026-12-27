package com.urntt.versionextra.client.assets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.ExtraBlockSounds;
import com.urntt.versionextra.record.MusicDisc;
import com.urntt.versionextra.sound.ExtraSounds;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Checks the lists of the newer release's files, and that the mod has something of its own for each. */
class NewerFilesTest {
	private static final String SHIELDS = "textures/entity/shield/";
	private static final String BANNERS = "textures/entity/banner/";

	private final NewerFiles files = NewerFiles.load();

	/** {@code updateNewerAssets} has to run again after a change to {@code features.json}. */
	@Test
	void theFilesAreExactlyThoseThatTheItemsUse() {
		Set<NewerFile> needed = new HashSet<>();
		for (String user : this.files.users()) {
			for (NewerFile file : this.files.neededBy(user)) {
				assertNotNull(file, user + " uses a file that files.json lacks");
				needed.add(file);
			}
		}
		assertEquals(needed, new HashSet<>(this.files.all()));
	}

	@Test
	void everyFileHasAPlace() {
		for (NewerFile file : this.files.all()) {
			assertTrue(file.object().matches("[0-9a-f]{2}/[0-9a-f]{40}") && file.size() > 0, file.path());
			assertEquals(file.path().endsWith(".png"), file.isInJar(), file.path());
			assertTrue(!file.isInJar() || file.offset() > 0 && file.compressed() > 0, file.path());
		}
	}

	@Test
	void everySoundEventHasSoundsOfVanilla() throws IOException, IllegalAccessException {
		JsonObject own;
		try (Reader reader = new InputStreamReader(NewerFilesTest.class.getResourceAsStream("/assets/version-extra/sounds.json"),
				StandardCharsets.UTF_8)) {
			own = new JsonParser().parse(reader).getAsJsonObject();
		}
		Set<String> events = new TreeSet<>();
		for (Map.Entry<String, JsonElement> event : own.entrySet()) {
			if (event.getKey().startsWith("music_disc.")) {
				continue;
			}
			events.add(event.getKey());
			assertEquals(category(event.getKey()), event.getValue().getAsJsonObject().get("category").getAsString(), event.getKey());
			for (JsonElement sound : event.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
				assertTrue(sound.getAsJsonObject().get("name").getAsString().startsWith("minecraft:"), event.getKey());
			}
		}
		assertEquals(new TreeSet<>(this.files.soundEvents().keySet()), events);
		Set<String> played = new TreeSet<>();
		for (Field field : ExtraSounds.class.getFields()) {
			Object sound = field.get(null);
			if (sound instanceof ExtraBlockSounds) {
				played.add(((ExtraBlockSounds) sound).getBreakSound());
				played.add(((ExtraBlockSounds) sound).getStepSound());
				played.add(((ExtraBlockSounds) sound).getPlaceSound());
			} else {
				played.add((String) sound);
			}
		}
		assertEquals(events.stream().map(event -> VersionExtraMod.MOD_ID + ":" + event).collect(Collectors.toSet()), played);
	}

	/** Jukeboxes play exactly the music that the mod can get, without having it all in memory. */
	@Test
	void everyDiscHasItsMusic() throws IOException {
		JsonObject own;
		try (Reader reader = new InputStreamReader(NewerFilesTest.class.getResourceAsStream("/assets/version-extra/sounds.json"),
				StandardCharsets.UTF_8)) {
			own = new JsonParser().parse(reader).getAsJsonObject();
		}
		Set<String> songs = new TreeSet<>();
		for (MusicDisc disc : MusicDisc.values()) {
			songs.add(disc.song());
			NewerFile music = this.files.music(disc.song());
			assertTrue(music.path().equals("sounds/records/" + disc.song() + ".ogg") && music.size() < 3_000_000 && !music.isInJar(), music.path());
			assertEquals("{\"category\":\"record\",\"sounds\":[{\"name\":\"version-extra:records/" + disc.song() + "\",\"stream\":true}]}",
					own.get(disc.sound()).toString());
		}
		assertEquals(songs, new TreeSet<>(this.files.songs()));
	}

	/** The volume slider that the newer game's code chooses for {@code event}. */
	private static String category(final String event) {
		if (event.equals("ui.stonecutter.select_recipe")) {
			return "master";
		}
		if (event.equals("entity.wind_charge.throw")) {
			return "neutral";
		}
		return event.startsWith("block.") || event.startsWith("ui.") || event.endsWith(".wind_burst") ? "block" : "player";
	}

	/** The patterns on shields are made from those on 1.8.9's banners. */
	@Test
	void everyTextureHasADrawingOfTheMod() {
		int patterns = 0;
		for (NewerFile file : this.files.all()) {
			if (file.path().startsWith(SHIELDS) && !file.path().startsWith(SHIELDS + "shield_base")) {
				patterns++;
				assertNotNull(NewerFilesTest.class.getResource("/assets/minecraft/" + file.path().replace(SHIELDS, BANNERS)), file.path());
			} else if (file.isInJar()) {
				assertNotNull(NewerFilesTest.class.getResource("/assets/version-extra/" + file.path()), file.path());
			}
		}
		assertTrue(patterns > 0, "shields should have patterns");
	}
}
