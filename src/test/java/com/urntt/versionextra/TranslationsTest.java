package com.urntt.versionextra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.versionextra.trim.TrimMaterial;
import com.urntt.versionextra.trim.TrimPattern;
import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.item.EnumDyeColor;
import org.junit.jupiter.api.Test;

/** Checks that both translations hold exactly the keys the mod uses, with the same values filled in. */
class TranslationsTest {
	private static final String LANG_DIRECTORY = "/assets/" + VersionExtraMod.MOD_ID + "/lang/";
	private static final String SOUNDS = "/assets/" + VersionExtraMod.MOD_ID + "/sounds.json";
	private static final String GLYPH_WIDTHS = "/assets/minecraft/font/glyph_sizes.bin";
	/** As in the game's own files, some texts name their values by number and hold them in another order in Chinese. */
	private static final Pattern PLACEHOLDER = Pattern.compile("%\\d\\$s|%[^%]|%%");
	/** Items cannot be created without the game, so their names are read from where the mod registers them. */
	private static final Path ITEMS = Paths.get("src/main/java/com/urntt/versionextra/item/ExtraItems.java");
	private static final Pattern ITEM = Pattern.compile(" add\\(\"([a-z_]+)\", new ");
	private static final Path BLOCKS = Paths.get("src/main/java/com/urntt/versionextra/block/ExtraBlocks.java");
	private static final Pattern BLOCK = Pattern.compile(" add\\(\"([a-z_]+)\", new ");
	/** Keys that the code spells out, such as those of screens. */
	private static final Path CODE = Paths.get("src/main/java");
	private static final Pattern WRITTEN_KEY = Pattern.compile("\"((?:container|item)\\.version-extra\\.[a-z_.]+[a-z])\"");
	/** The causes of death that 1.8.9 does not have, each alone and with someone who fought the player. */
	private static final List<String> DEATHS = Arrays.asList("fireworks", "flyIntoWall");
	private static final List<String> NEWER_ASSETS_KEYS = Arrays.asList("title", "question", "otherwise", "download", "retry",
			"decline", "progress", "failed", "complete");

	@Test
	void bothLanguagesHoldExactlyTheUsedKeys() throws IOException {
		TreeSet<String> used = usedKeys();
		assertEquals(used, new TreeSet<>(load("en_US").keySet()), "en_US.lang should hold exactly the keys in use");
		assertEquals(used, new TreeSet<>(load("zh_CN").keySet()), "zh_CN.lang should hold exactly the keys in use");
	}

	@Test
	void bothLanguagesFillInTheSameValues() throws IOException {
		Map<String, String> chinese = load("zh_CN");
		for (Map.Entry<String, String> english : load("en_US").entrySet()) {
			assertEquals(placeholders(english.getValue()), placeholders(chinese.get(english.getKey())), english.getKey());
		}
	}

	/**
	 * 1.8.9 reads the width of a glyph from one signed byte, so one that starts in the right half of its cell, such as the
	 * fullwidth left parenthesis, moves the rest of the line far off the screen.
	 */
	@Test
	void everyCharacterHasAWidth() throws IOException {
		byte[] widths = new byte[Character.MAX_VALUE + 1];
		try (DataInputStream stream = new DataInputStream(TranslationsTest.class.getResourceAsStream(GLYPH_WIDTHS))) {
			stream.readFully(widths);
		}
		for (String language : new String[] {"en_US", "zh_CN"}) {
			for (Map.Entry<String, String> entry : load(language).entrySet()) {
				for (char character : entry.getValue().toCharArray()) {
					assertTrue(widths[character] > 0 || character == ' ',
							language + ": " + entry.getKey() + " uses \"" + character + "\", which the game cannot show");
				}
			}
		}
	}

	private static List<String> placeholders(final String text) {
		List<String> placeholders = new ArrayList<>();
		Matcher matcher = PLACEHOLDER.matcher(text);
		while (matcher.find()) {
			placeholders.add(matcher.group());
		}
		if (text.contains("$s")) {
			Collections.sort(placeholders);
		}
		return placeholders;
	}

	private static TreeSet<String> usedKeys() throws IOException {
		TreeSet<String> keys = new TreeSet<>();
		Matcher items = ITEM.matcher(new String(Files.readAllBytes(ITEMS), StandardCharsets.UTF_8));
		while (items.find()) {
			keys.add("item." + VersionExtraMod.MOD_ID + "." + items.group(1) + ".name");
		}
		Matcher blocks = BLOCK.matcher(new String(Files.readAllBytes(BLOCKS), StandardCharsets.UTF_8));
		while (blocks.find()) {
			keys.add("tile." + VersionExtraMod.MOD_ID + "." + blocks.group(1) + ".name");
		}
		for (TrimPattern pattern : TrimPattern.values()) {
			keys.add(pattern.nameKey());
		}
		for (TrimMaterial material : TrimMaterial.values()) {
			keys.add(material.nameKey());
		}
		try (Stream<Path> files = Files.walk(CODE)) {
			for (Path file : files.filter(path -> path.toString().endsWith(".java")).collect(Collectors.toList())) {
				Matcher written = WRITTEN_KEY.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
				while (written.find()) {
					keys.add(written.group(1));
				}
			}
		}
		assertFalse(keys.isEmpty(), "the mod should have items");
		for (EnumDyeColor color : EnumDyeColor.values()) {
			keys.add("item." + VersionExtraMod.MOD_ID + ".shield." + color.getUnlocalizedName() + ".name");
		}
		for (String key : NEWER_ASSETS_KEYS) {
			keys.add("screen." + VersionExtraMod.MOD_ID + ".newer_assets." + key);
		}
		for (Map.Entry<String, JsonElement> sound : sounds().entrySet()) {
			keys.add("subtitles." + VersionExtraMod.MOD_ID + "." + sound.getKey());
		}
		for (String death : DEATHS) {
			keys.add("death.attack." + death);
			keys.add("death.attack." + death + ".player");
		}
		return keys;
	}

	/** The mod's sounds, which version-forge's subtitles name. */
	private static JsonObject sounds() throws IOException {
		try (Reader reader = new InputStreamReader(TranslationsTest.class.getResourceAsStream(SOUNDS), StandardCharsets.UTF_8)) {
			return new JsonParser().parse(reader).getAsJsonObject();
		}
	}

	/** Reads a 1.8.9 {@code .lang} file: one {@code key=value} per line. */
	private static Map<String, String> load(final String language) throws IOException {
		Map<String, String> entries = new LinkedHashMap<>();
		try (InputStream stream = TranslationsTest.class.getResourceAsStream(LANG_DIRECTORY + language + ".lang")) {
			assertNotNull(stream, language + ".lang should exist");
			BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
			String line;
			while ((line = reader.readLine()) != null) {
				if (!line.isEmpty() && !line.startsWith("#")) {
					String[] parts = line.split("=", 2);
					assertEquals(2, parts.length, "every line should be key=value: " + line);
					assertNull(entries.put(parts[0], parts[1]), "duplicate key " + parts[0]);
				}
			}
		}
		return entries;
	}
}
