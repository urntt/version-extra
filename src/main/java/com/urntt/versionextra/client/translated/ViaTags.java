package com.urntt.versionextra.client.translated;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.nbt.NBTTagCompound;

/**
 * What ViaBackwards and ViaRewind write into the data of an item that they turn into an older one: for each step between two
 * releases that did so, the item's number before it. As the step from the newest of these releases came first, its number is
 * that of the real item.
 */
final class ViaTags {
	/** The names of the mod's items by their numbers, for the release that brought each. */
	private static final String FILE = "/assets/version-extra/original_items.json";
	/** For example {@code VB|Protocol1_13To1_12_2|id}, which has the number in 1.13. */
	private static final Pattern STEP = Pattern.compile("[^|]*\\|Protocol(\\d+(?:_\\d+)*)To[^|]*\\|");
	private static final String ID = "|id";
	private static final String DATA = "data";
	/** Where newer releases of ViaVersion note the item's number in 1.21.5. */
	private static final String HASHES = "VV|original_hashes";
	private static final String HASHES_ID = "id";
	/** Undyed and purple shulker boxes become the same, of which the former are far more common. */
	private static final String UNDYED = "shulker_box";
	private static final String PURPLE = "purple_shulker_box";
	private static final int PURPLE_ID = 563;
	private static final int NUMBER = 99;
	private static final Map<String, Map<String, String>> NAMES = load();

	/** The name of the item in the newer game, without its namespace. The colors of concrete stand in the metadata instead. */
	final String name;
	/** The tag for the item's metadata or wear before the step, if it had one. */
	private final String dataTag;

	private ViaTags(final String name, final String dataTag) {
		this.name = name;
		this.dataTag = dataTag;
	}

	private static Map<String, Map<String, String>> load() {
		try (InputStream file = ViaTags.class.getResourceAsStream(FILE);
				InputStreamReader reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
			return new Gson().fromJson(reader, new TypeToken<Map<String, Map<String, String>>>() { }.getType());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Which of the mod's items the one with the data {@code tag} was, or {@code null} if it is none of them. */
	static ViaTags of(final NBTTagCompound tag) {
		String newest = null;
		int[] newestVersion = {};
		for (String key : tag.getKeySet()) {
			if (!key.endsWith(ID) || !tag.hasKey(key, NUMBER)) {
				continue;
			}
			Matcher step = STEP.matcher(key);
			if (step.lookingAt()) {
				int[] version = Arrays.stream(step.group(1).split("_")).mapToInt(Integer::parseInt).toArray();
				if (newest == null || isNewer(version, newestVersion)) {
					newest = key;
					newestVersion = version;
				}
			}
		}
		if (newest == null) {
			return null;
		}
		Matcher step = STEP.matcher(newest);
		step.lookingAt();
		String name = NAMES.getOrDefault(step.group(1).replace('_', '.'), Collections.emptyMap()).get(Integer.toString(tag.getInteger(newest)));
		if (UNDYED.equals(name) && tag.getCompoundTag(HASHES).getInteger(HASHES_ID) == PURPLE_ID) {
			name = PURPLE;
		}
		return name == null ? null : new ViaTags(name, step.group() + DATA);
	}

	private static boolean isNewer(final int[] version, final int[] other) {
		for (int part = 0; part < Math.min(version.length, other.length); part++) {
			if (version[part] != other[part]) {
				return version[part] > other[part];
			}
		}
		return version.length > other.length;
	}

	/** The metadata or wear that the item had, which it still has as {@code current} unless a step had to write it down. */
	int data(final NBTTagCompound tag, final int current) {
		return tag.hasKey(this.dataTag, NUMBER) ? tag.getInteger(this.dataTag) : current;
	}

	/** Every name in the file, for tests. */
	static Map<String, String> names() {
		Map<String, String> names = new HashMap<>();
		NAMES.forEach((version, items) -> items.forEach((id, name) -> names.put(version + ":" + id, name)));
		return names;
	}
}
