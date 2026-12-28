package com.urntt.versionextra.client.translated;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.Test;

/** What the tags look like was measured with ViaBackwards and ViaRewind, in front of a server of the newer game. */
class ViaTagsTest {
	private static NBTTagCompound tag(final String... namesAndNumbers) {
		NBTTagCompound tag = new NBTTagCompound();
		for (int index = 0; index < namesAndNumbers.length; index += 2) {
			tag.setInteger(namesAndNumbers[index], Integer.parseInt(namesAndNumbers[index + 1]));
		}
		return tag;
	}

	@Test
	void theNumberTellsTheItem() {
		assertEquals("trident", ViaTags.of(tag("VB|Protocol1_13To1_12_2|id", "781")).name);
		assertEquals("shield", ViaTags.of(tag("VR|Protocol1_9To1_8|id", "442")).name);
		assertEquals("music_disc_flurry", ViaTags.of(tag("VB|Protocol26_4To26_3|id", "1493")).name);
		assertEquals("concrete", ViaTags.of(tag("VB|Protocol1_12To1_11_1|id", "251")).name);
	}

	/** 1.9 is older than 1.13, and 1.21.11 newer than 1.21.9, although their names sort the other way. */
	@Test
	void theNewestStepCounts() {
		assertEquals("diamond_spear", ViaTags.of(tag("VB|Protocol1_21_9To1_21_7|id", "5", "VB|Protocol1_21_11To1_21_9|id", "1301",
				"VB|Protocol1_13To1_12_2|id", "781", "VR|Protocol1_9To1_8|id", "442")).name);
		assertEquals("trident", ViaTags.of(tag("VR|Protocol1_9To1_8|id", "442", "VB|Protocol1_13To1_12_2|id", "781")).name);
	}

	@Test
	void otherItemsStay() {
		assertNull(ViaTags.of(new NBTTagCompound()));
		assertNull(ViaTags.of(tag("VB|Protocol1_13To1_12_2|id", "1")), "an item that the mod does not have");
		assertNull(ViaTags.of(tag("VB|Protocol1_99To1_98|id", "781")), "a release that brought nothing");
		assertNull(ViaTags.of(tag("id", "781", "|id", "781", "VV|original_hashes", "3")));
		// Whatever is newer than the mod is not the item that has the same number in an older step.
		assertNull(ViaTags.of(tag("VB|Protocol1_13To1_12_2|id", "781", "VB|Protocol27_1To26_4|id", "9")));
	}

	@Test
	void theWearMayStandBesides() {
		NBTTagCompound tag = tag("VR|Protocol1_9To1_8|id", "443", "VR|Protocol1_9To1_8|data", "431", "VB|Protocol1_13To1_12_2|data", "7");
		assertEquals(431, ViaTags.of(tag).data(tag, 0));
		tag.removeTag("VR|Protocol1_9To1_8|data");
		assertEquals(12, ViaTags.of(tag).data(tag, 12));
	}

	@Test
	void purpleBoxesAreToldApart() throws NBTException {
		NBTTagCompound tag = tag("VB|Protocol1_11To1_10|id", "229");
		assertEquals("shulker_box", ViaTags.of(tag).name);
		tag.setTag("VV|original_hashes", JsonToNBT.getTagFromJson("{id:552}"));
		assertEquals("shulker_box", ViaTags.of(tag).name);
		tag.setTag("VV|original_hashes", JsonToNBT.getTagFromJson("{id:563}"));
		assertEquals("purple_shulker_box", ViaTags.of(tag).name);
	}

	@Test
	void noNameIsThereTwice() {
		Map<String, String> names = ViaTags.names();
		assertTrue(names.size() > 150, "all items should be in the file, not only " + names.size());
		assertEquals(names.size(), names.values().stream().distinct().count());
		assertNotNull(names.get("1.13:781"));
	}
}
