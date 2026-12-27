package com.urntt.versionextra.client.assets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.versionextra.VersionExtraMod;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Checks what the game would only complain about in its log, before it shows a black and purple block. */
class ModelsTest {
	private static final Path ASSETS = Paths.get("src/main/resources/assets", VersionExtraMod.MOD_ID);
	private static final String BUILT_IN = "builtin/";

	@Test
	void everyModelCanBeRead() throws IOException {
		TreeSet<String> wrong = new TreeSet<>();
		List<Path> models = files("models");
		assertFalse(models.isEmpty(), "there should be models");
		for (Path path : models) {
			String name = ASSETS.relativize(path).toString();
			JsonObject model = read(path).getAsJsonObject();
			// 1.8.9 refuses a model with both.
			if (model.has("elements") == model.has("parent")) {
				wrong.add(name + " needs either elements or a parent");
			}
			if (model.has("parent") && !model.get("parent").getAsString().contains(BUILT_IN) && !exists("models", model.get("parent").getAsString(), ".json")) {
				wrong.add(name + " has no parent " + model.get("parent").getAsString());
			}
			if (model.has("textures")) {
				for (Map.Entry<String, JsonElement> texture : model.getAsJsonObject("textures").entrySet()) {
					String value = texture.getValue().getAsString();
					if (!value.startsWith("#") && !exists("textures", value, ".png")) {
						wrong.add(name + " has no texture " + value);
					}
				}
			}
		}
		assertEquals(new TreeSet<String>(), wrong);
	}

	@Test
	void everyBlockStateHasItsModel() throws IOException {
		TreeSet<String> wrong = new TreeSet<>();
		for (Path path : files("blockstates")) {
			findModels(read(path), model -> {
				String name = model.contains(":") ? model.replace(":", ":block/") : "block/" + model;
				if (!exists("models", name, ".json")) {
					wrong.add(ASSETS.relativize(path) + " has no model " + model);
				}
			});
		}
		assertEquals(new TreeSet<String>(), wrong);
	}

	private static void findModels(final JsonElement element, final Consumer<String> found) {
		if (element.isJsonArray()) {
			element.getAsJsonArray().forEach(child -> findModels(child, found));
		} else if (element.isJsonObject()) {
			for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
				if (entry.getKey().equals("model")) {
					found.accept(entry.getValue().getAsString());
				} else {
					findModels(entry.getValue(), found);
				}
			}
		}
	}

	private static List<Path> files(final String directory) throws IOException {
		try (Stream<Path> files = Files.walk(ASSETS.resolve(directory))) {
			return files.filter(Files::isRegularFile).collect(Collectors.toList());
		}
	}

	private static JsonElement read(final Path path) throws IOException {
		return new JsonParser().parse(new String(Files.readAllBytes(path), StandardCharsets.UTF_8));
	}

	private static boolean exists(final String directory, final String name, final String extension) {
		int colon = name.indexOf(':');
		String domain = colon < 0 ? "minecraft" : name.substring(0, colon);
		return ModelsTest.class.getResource("/assets/" + domain + "/" + directory + "/" + name.substring(colon + 1) + extension) != null;
	}
}
