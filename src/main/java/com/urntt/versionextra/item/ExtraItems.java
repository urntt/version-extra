package com.urntt.versionextra.item;

import com.urntt.versionextra.VersionExtraMod;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** The mod's items. */
public final class ExtraItems {
	private static final Map<String, Item> ALL = new LinkedHashMap<>();
	public static final ItemShield SHIELD = add("shield", new ItemShield());
	public static final ItemElytra ELYTRA = add("elytra", new ItemElytra());
	public static final ItemTotem TOTEM = add("totem_of_undying", new ItemTotem());

	private ExtraItems() {
	}

	private static <T extends Item> T add(final String name, final T item) {
		item.setUnlocalizedName(VersionExtraMod.MOD_ID + "." + name);
		ALL.put(name, item);
		return item;
	}

	public static void register() {
		ALL.forEach((name, item) -> GameRegistry.registerItem(item, name));
	}

	/** Every item by its name, without the mod's id. */
	public static Map<String, Item> all() {
		return Collections.unmodifiableMap(ALL);
	}
}
