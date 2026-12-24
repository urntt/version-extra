package com.urntt.versionextra.client.trim;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.util.EnumChatFormatting;

/**
 * Colors in tooltips that are none of the game's sixteen. They are marked by formatting codes, which have no width, and end
 * with a similar one of the sixteen for everything that draws tooltips in another way than Forge.
 */
public final class ExactColor {
	private static final char CODE = '\u00A7';
	private static final int DIGITS = 6;
	private static final int HEXADECIMAL = 16;
	private static final Pattern MARK = Pattern.compile("^(?:\u00A7.)*?\u00A7#((?:\u00A7[0-9a-f]){6})\u00A7[0-9a-f]");

	private ExactColor() {
	}

	/** What {@code text} has to be instead for it to be drawn in {@code color}. */
	static String of(final int color, final EnumChatFormatting similar, final String text) {
		StringBuilder marked = new StringBuilder().append(CODE).append('#');
		for (char digit : String.format("%0" + DIGITS + "x", color).toCharArray()) {
			marked.append(CODE).append(digit);
		}
		return marked.append(similar).append(text).toString();
	}

	/** The color of a line of a tooltip, or {@code otherwise} if it has none of its own. */
	public static int color(final String line, final int otherwise) {
		Matcher mark = MARK.matcher(line);
		return mark.find() ? Integer.parseInt(mark.group(1).replace(String.valueOf(CODE), ""), HEXADECIMAL) : otherwise;
	}

	/** What to draw of {@code line}. */
	public static String text(final String line) {
		Matcher mark = MARK.matcher(line);
		return mark.find() ? line.substring(mark.end()) : line;
	}
}
