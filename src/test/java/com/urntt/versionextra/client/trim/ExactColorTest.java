package com.urntt.versionextra.client.trim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.EnumChatFormatting;
import org.junit.jupiter.api.Test;

class ExactColorTest {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int COPPER = 0x0B468D;

	@Test
	void aMarkedLineHasItsColorAndText() {
		String line = ExactColor.of(COPPER, EnumChatFormatting.GOLD, " Copper Material");
		assertEquals(COPPER, ExactColor.color(line, WHITE));
		assertEquals(" Copper Material", ExactColor.text(line));
		assertEquals(" Copper Material", EnumChatFormatting.getTextWithoutFormattingCodes(line.replace("\u00A7#", "")));
	}

	/** The game puts a color of its own before every line of a tooltip. */
	@Test
	void aMarkCountsAfterOtherCodes() {
		String line = EnumChatFormatting.GRAY + ExactColor.of(COPPER, EnumChatFormatting.GOLD, "text");
		assertEquals(COPPER, ExactColor.color(line, WHITE));
		assertEquals("text", ExactColor.text(line));
	}

	@Test
	void otherLinesStay() {
		for (String line : new String[] {"", "Iron Helmet", "\u00A77Protection II", "a \u00A7#\u00A71\u00A72\u00A73\u00A74\u00A75\u00A76\u00A7f"}) {
			assertEquals(WHITE, ExactColor.color(line, WHITE), line);
			assertEquals(line, ExactColor.text(line));
		}
	}
}
