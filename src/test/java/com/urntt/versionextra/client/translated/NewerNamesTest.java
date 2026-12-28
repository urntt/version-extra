package com.urntt.versionextra.client.translated;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class NewerNamesTest {
	@Test
	void renamedItemsHaveTheirOlderNames() {
		assertEquals("wool:14", NewerNames.older("red_wool"));
		assertEquals("dye:15", NewerNames.older("bone_meal"));
		assertEquals("log2:1", NewerNames.older("dark_oak_log"));
		assertEquals("record_cat:0", NewerNames.older("music_disc_cat"));
	}

	@Test
	void othersHaveNone() {
		assertNull(NewerNames.older("diamond_sword"), "the same in both");
		assertNull(NewerNames.older("sniffer_egg"), "in neither");
	}
}
