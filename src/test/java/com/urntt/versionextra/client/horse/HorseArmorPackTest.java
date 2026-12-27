package com.urntt.versionextra.client.horse;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Checks what becomes of the colors of 1.8.9's diamond horse armor. */
final class HorseArmorPackTest {
	@Test
	void diamondBecomesNetheriteOfTheSameBrightness() {
		assertEquals(0xFF1C1719, HorseArmorPack.recolor(0xFF001010, HorseArmorPack.NETHERITE));
		assertEquals(0xFF494044, HorseArmorPack.recolor(0xFF408888, HorseArmorPack.NETHERITE));
		assertEquals(0xFF85797F, HorseArmorPack.recolor(0xFFE0FFFF, HorseArmorPack.NETHERITE));
	}

	@Test
	void diamondBecomesCopper() {
		assertEquals(0xFF4E2318, HorseArmorPack.recolor(0xFF001010, HorseArmorPack.COPPER));
		assertEquals(0xFFAB5A3C, HorseArmorPack.recolor(0xFF408888, HorseArmorPack.COPPER));
		assertEquals(0xFFF2AC8D, HorseArmorPack.recolor(0xFFE0FFFF, HorseArmorPack.COPPER));
	}

	@Test
	void leatherAndRoomStay() {
		assertEquals(0xFF6B4A2B, HorseArmorPack.recolor(0xFF6B4A2B, HorseArmorPack.NETHERITE));
		assertEquals(0, HorseArmorPack.recolor(0, HorseArmorPack.NETHERITE));
	}

	@Test
	void transparencyStays() {
		assertEquals(0x801C1719, HorseArmorPack.recolor(0x80001010, HorseArmorPack.NETHERITE));
	}
}
