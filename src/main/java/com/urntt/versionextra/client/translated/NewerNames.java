package com.urntt.versionextra.client.translated;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.Dyes;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.item.ExtraItems;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.nbt.NBTTagCompound;

/** The items inside others, for example in a bundle, which ViaVersion and its family leave with the names of the newer game. */
final class NewerNames {
	/** Those that have another name in 1.8.9, with their name and metadata there. */
	private static final String FILE = "/assets/version-extra/older_names.json";
	private static final String ID = "id";
	private static final String DAMAGE = "Damage";
	private static final String DATA = "tag";
	private static final Map<String, String> OLDER = load();

	private NewerNames() {
	}

	private static Map<String, String> load() {
		try (InputStream file = NewerNames.class.getResourceAsStream(FILE);
				InputStreamReader reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
			return new Gson().fromJson(reader, new TypeToken<Map<String, String>>() { }.getType());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** The name and the metadata, with a colon between them, that 1.8.9 has for the item with the {@code name}, or {@code null} if it is the same. */
	static String older(final String name) {
		return OLDER.get(name);
	}

	/** Gives the saved {@code stack} the name that its item has here. One that 1.8.9 and the mod lack keeps its own and so cannot be shown. */
	static void replace(final NBTTagCompound stack) {
		String name = OriginalItems.withoutNamespace(stack.getString(ID));
		short data = stack.getCompoundTag(DATA).getShort(DAMAGE);
		if (ExtraItems.all().containsKey(name) || ExtraBlocks.all().containsKey(name)) {
			name = VersionExtraMod.MOD_ID + ":" + name;
		} else if (older(name) != null) {
			String[] older = older(name).split(":");
			name = older[0];
			data = Short.parseShort(older[1]);
		} else {
			for (EnumDyeColor color : EnumDyeColor.values()) {
				String prefix = Dyes.newerName(color) + "_";
				String block = name.startsWith(prefix) ? name.substring(prefix.length()) : "";
				if (ExtraBlocks.all().containsKey(block)) {
					name = VersionExtraMod.MOD_ID + ":" + block;
					data = (short) color.getMetadata();
				}
			}
		}
		stack.setString(ID, name);
		stack.setShort(DAMAGE, data);
	}
}
