package com.urntt.versionextra.height;

import com.urntt.versionextra.VersionExtraMod;
import java.util.Arrays;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/**
 * Saves what chunks have at the new heights. That has a place of its own in the chunk's data, as 1.8.9 without the mod
 * throws chunks away that have more sections than it knows.
 */
public final class SavedSections {
	private static final String KEY = VersionExtraMod.MOD_ID;
	private static final String SECTIONS = "Sections";
	private static final String HEIGHTS = "HeightMap";
	private static final String NUMBER = "Y";
	private static final String BLOCKS = "Blocks";
	private static final String BLOCK_LIGHT = "BlockLight";
	private static final String SKY_LIGHT = "SkyLight";
	private static final int COMPOUND = 10;
	private static final int OLD_COUNT = HeightRange.OLD.top() >> Sections.BITS;

	private SavedSections() {
	}

	/** The sections that 1.8.9 knows. */
	public static ExtendedBlockStorage[] old(final ExtendedBlockStorage[] sections) {
		return sections.length > OLD_COUNT ? Arrays.copyOf(sections, OLD_COUNT) : sections;
	}

	/** The heights of the columns as 1.8.9 can use them. */
	public static int[] old(final int[] heights) {
		int[] old = heights.clone();
		for (int i = 0; i < old.length; i++) {
			old[i] = Math.min(Math.max(old[i], HeightRange.OLD.bottom()), HeightRange.OLD.top());
		}
		return old;
	}

	public static void write(final World world, final Chunk chunk, final NBTTagCompound data) {
		if (!Heights.isTall(world)) {
			return;
		}
		NBTTagList saved = new NBTTagList();
		ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
		for (int index = OLD_COUNT; index < sections.length; index++) {
			if (sections[index] != null) {
				saved.appendTag(write(sections[index]));
			}
		}
		if (saved.hasNoTags()) {
			return;
		}
		NBTTagCompound own = new NBTTagCompound();
		own.setTag(SECTIONS, saved);
		own.setIntArray(HEIGHTS, chunk.getHeightMap().clone());
		data.setTag(KEY, own);
	}

	private static NBTTagCompound write(final ExtendedBlockStorage section) {
		char[] blocks = section.getData();
		int[] saved = new int[blocks.length];
		for (int i = 0; i < saved.length; i++) {
			saved[i] = blocks[i];
		}
		NBTTagCompound data = new NBTTagCompound();
		data.setByte(NUMBER, (byte) (section.getYLocation() >> Sections.BITS));
		data.setIntArray(BLOCKS, saved);
		data.setByteArray(BLOCK_LIGHT, section.getBlocklightArray().getData().clone());
		if (section.getSkylightArray() != null) {
			data.setByteArray(SKY_LIGHT, section.getSkylightArray().getData().clone());
		}
		return data;
	}

	/** Called once the chunk has what 1.8.9 saved. */
	public static void read(final World world, final Chunk chunk, final NBTTagCompound data) {
		if (!Heights.isTall(world)) {
			return;
		}
		int[] heights = chunk.getHeightMap();
		if (!data.hasKey(KEY, COMPOUND)) {
			// A column without anything in the way of the light now goes down to the new bottom.
			for (int i = 0; i < heights.length; i++) {
				heights[i] = heights[i] <= HeightRange.OLD.bottom() ? Heights.bottom(world) : heights[i];
			}
			return;
		}
		NBTTagCompound own = data.getCompoundTag(KEY);
		ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
		NBTTagList saved = own.getTagList(SECTIONS, COMPOUND);
		for (int i = 0; i < saved.tagCount(); i++) {
			ExtendedBlockStorage section = read(saved.getCompoundTagAt(i), !world.provider.getHasNoSky());
			if (Heights.isInside(world, section.getYLocation())) {
				sections[Sections.index(world, section.getYLocation() >> Sections.BITS)] = section;
			}
		}
		chunk.setHeightMap(own.getIntArray(HEIGHTS));
	}

	private static ExtendedBlockStorage read(final NBTTagCompound data, final boolean hasSky) {
		ExtendedBlockStorage section = new ExtendedBlockStorage(data.getByte(NUMBER) << Sections.BITS, hasSky);
		int[] saved = data.getIntArray(BLOCKS);
		char[] blocks = section.getData();
		for (int i = 0; i < Math.min(saved.length, blocks.length); i++) {
			blocks[i] = (char) saved[i];
		}
		section.setBlocklightArray(new NibbleArray(data.getByteArray(BLOCK_LIGHT)));
		if (hasSky) {
			section.setSkylightArray(new NibbleArray(data.getByteArray(SKY_LIGHT)));
		}
		section.removeInvalidBlocks();
		return section;
	}
}
