package com.urntt.versionextra.client.translated;

import com.urntt.versionextra.enchantment.ExtraEnchantment;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;

/** Turns the lines of text that ViaBackwards writes in place of enchantments that the older game lacks into the mod's enchantments. */
final class OriginalEnchantments {
	private static final String DISPLAY = "display";
	private static final String LORE = "Lore";
	/** What ViaBackwards keeps of the text as it was before 1.14, where a level is a name to translate. */
	private static final String NEWER_LORE = "|Lore";
	private static final Pattern NEWER_LEVEL = Pattern.compile("enchantment\\.level\\.(\\d+)");
	/** The color of enchantments, and the level in Roman numbers. */
	private static final Pattern LINE = Pattern.compile("\u00A77(?<name>[A-Z][A-Za-z ]*?)(?: (?<level>[IVX]+))?");
	private static final List<String> LEVELS = Arrays.asList("I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X");
	/** Marks an enchantment that only makes the item shimmer. */
	private static final String DUMMY = "|DummyEnchant";
	private static final String HIDDEN = "HideFlags";
	private static final int HIDDEN_ENCHANTMENTS = 1;
	private static final String ID = "id";
	private static final String LEVEL = "lvl";
	private static final int LIST = 9;
	private static final int STRING = 8;
	private static final int COMPOUND = 10;

	private OriginalEnchantments() {
	}

	/** Changes {@code tag}, whose enchantments are in the list called {@code key}. */
	static void restore(final NBTTagCompound tag, final String key) {
		NBTTagList enchantments = withoutDummy(tag, tag.getTagList(key, COMPOUND));
		NBTTagCompound display = tag.getCompoundTag(DISPLAY);
		NBTTagList lines = display.getTagList(LORE, STRING);
		NBTTagList kept = new NBTTagList();
		for (int index = 0; index < lines.tagCount(); index++) {
			String line = lines.getStringTagAt(index);
			Matcher text = LINE.matcher(line);
			ExtraEnchantment enchantment = text.matches() ? named(text.group("name")) : null;
			if (enchantment == null) {
				kept.appendTag(new NBTTagString(line));
				continue;
			}
			NBTTagCompound restored = new NBTTagCompound();
			restored.setShort(ID, (short) enchantment.effectId);
			restored.setShort(LEVEL, (short) level(text.group("level"), display, index));
			enchantments.appendTag(restored);
		}
		if (kept.tagCount() == 0) {
			display.removeTag(LORE);
		} else {
			display.setTag(LORE, kept);
		}
		if (enchantments.tagCount() == 0) {
			tag.removeTag(key);
		} else {
			tag.setTag(key, enchantments);
		}
	}

	private static NBTTagList withoutDummy(final NBTTagCompound tag, final NBTTagList enchantments) {
		if (tag.getKeySet().stream().noneMatch(key -> key.endsWith(DUMMY))) {
			return enchantments;
		}
		int hidden = tag.getInteger(HIDDEN) & ~HIDDEN_ENCHANTMENTS;
		if (hidden == 0) {
			tag.removeTag(HIDDEN);
		} else {
			tag.setInteger(HIDDEN, hidden);
		}
		NBTTagList real = new NBTTagList();
		for (int index = 0; index < enchantments.tagCount(); index++) {
			if (enchantments.getCompoundTagAt(index).getShort(LEVEL) > 0) {
				real.appendTag(enchantments.getCompoundTagAt(index));
			}
		}
		return real;
	}

	/** The one of the mod with this English {@code name}, or {@code null}. */
	private static ExtraEnchantment named(final String name) {
		String wanted = name.toLowerCase(Locale.ROOT).replace(' ', '_');
		return ExtraEnchantment.all().stream().filter(enchantment -> enchantment.id().equals(wanted)).findFirst().orElse(null);
	}

	private static int level(final String roman, final NBTTagCompound display, final int index) {
		if (roman != null && LEVELS.contains(roman)) {
			return LEVELS.indexOf(roman) + 1;
		}
		for (String key : display.getKeySet().stream().filter(key -> key.endsWith(NEWER_LORE)).collect(Collectors.toList())) {
			if (display.hasKey(key, LIST)) {
				Matcher level = NEWER_LEVEL.matcher(display.getTagList(key, STRING).getStringTagAt(index));
				if (level.find()) {
					return Integer.parseInt(level.group(1));
				}
			}
		}
		return 1;
	}
}
