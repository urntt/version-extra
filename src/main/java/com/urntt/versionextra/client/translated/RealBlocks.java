package com.urntt.versionextra.client.translated;

import com.urntt.versionextra.block.Dyes;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.height.Heights;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.BlockPos;
import net.minecraft.world.chunk.Chunk;

/** Puts the mod's blocks where a newer server says that they are, over what ViaVersion and its family have made of them. */
final class RealBlocks {
	private static final int SECTION_BLOCKS = 4096;
	/** Tells the renderer, but no neighbors: what they do about it is up to the server. */
	private static final int SHOW_ONLY = 2;

	private final Map<String, IBlockState> known = new HashMap<>();

	/** The names of all blocks that the mod has, as the newer game gives them. */
	static List<String> names() {
		List<String> names = new ArrayList<>();
		ExtraBlocks.all().forEach((name, block) -> {
			if (ExtraBlocks.isColored(block)) {
				for (EnumDyeColor color : EnumDyeColor.values()) {
					names.add(Dyes.newerName(color) + "_" + name);
				}
			} else {
				names.add(name);
			}
		});
		return names;
	}

	/** The block that commands of the newer game call {@code name}, for example {@code minecraft:barrel[facing=up,open=false]}, or {@code null}. */
	IBlockState find(final String name) {
		return this.known.computeIfAbsent(name, RealBlocks::parse);
	}

	private static IBlockState parse(final String name) {
		int properties = name.indexOf('[');
		String id = OriginalItems.withoutNamespace(properties < 0 ? name : name.substring(0, properties));
		IBlockState state = named(id);
		if (state == null || properties < 0) {
			return state;
		}
		for (String property : name.substring(properties + 1, name.length() - 1).split(",")) {
			String[] value = property.split("=", 2);
			state = with(state, value[0], value[value.length - 1]);
		}
		return state;
	}

	private static IBlockState named(final String id) {
		Block block = ExtraBlocks.all().get(id);
		if (block != null) {
			return block.getDefaultState();
		}
		for (EnumDyeColor color : EnumDyeColor.values()) {
			String prefix = Dyes.newerName(color) + "_";
			block = id.startsWith(prefix) ? ExtraBlocks.all().get(id.substring(prefix.length())) : null;
			if (block != null && ExtraBlocks.isColored(block)) {
				return block.getStateFromMeta(color.getMetadata());
			}
		}
		return null;
	}

	/** The mod's blocks have the newer game's properties, except those that 1.8.9 has no use for, such as water in them. */
	private static IBlockState with(final IBlockState state, final String name, final String value) {
		for (IProperty<?> property : state.getPropertyNames()) {
			if (property.getName().equals(name)) {
				return with(state, property, value);
			}
		}
		return state;
	}

	private static <T extends Comparable<T>> IBlockState with(final IBlockState state, final IProperty<T> property, final String value) {
		for (T allowed : property.getAllowedValues()) {
			if (property.getName(allowed).equals(value)) {
				return state.withProperty(property, allowed);
			}
		}
		return state;
	}

	void change(final WorldClient world, final BlockPos pos, final String name) {
		IBlockState state = this.find(name);
		if (state != null && Heights.isInside(world, pos.getY()) && world.isBlockLoaded(pos, false)) {
			world.setBlockState(pos, state, SHOW_ONLY);
		}
	}

	/**
	 * Replaces blocks of a section. Their light is what the server has sent with the chunk.
	 *
	 * @param runs see {@code ContentMessage.Section} of urntt/version
	 */
	void fill(final WorldClient world, final int sectionX, final int sectionY, final int sectionZ, final List<String> palette, final int[] runs) {
		int bottom = sectionY << 4;
		Chunk chunk = world.getChunkFromChunkCoords(sectionX, sectionZ);
		// The game has an empty one for all that are too far away.
		if (!Heights.isInside(world, bottom) || chunk.isEmpty()) {
			return;
		}
		int index = 0;
		for (int run = 0; run + 1 < runs.length; run += 2) {
			IBlockState state = runs[run] == 0 ? null : this.find(palette.get(runs[run] - 1));
			int end = Math.min(index + runs[run + 1], SECTION_BLOCKS);
			for (; index < end; index++) {
				if (state != null) {
					chunk.setBlockState(new BlockPos((sectionX << 4) + (index & 15), bottom + (index >> 8), (sectionZ << 4) + (index >> 4 & 15)), state);
				}
			}
		}
		world.markBlockRangeForRenderUpdate(sectionX << 4, bottom, sectionZ << 4, (sectionX << 4) + 15, bottom + 15, (sectionZ << 4) + 15);
	}
}
