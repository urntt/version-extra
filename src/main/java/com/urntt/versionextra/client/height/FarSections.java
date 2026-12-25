package com.urntt.versionextra.client.height;

import com.urntt.versionextra.height.Heights;
import com.urntt.versionextra.height.Sections;
import com.urntt.versionextra.height.TallChunk;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S21PacketChunkData;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/** Puts what {@link FarChunks} brought into the chunks where it belongs. */
public final class FarSections {
	/** The far chunk whose real one, which comes right after it, is not there yet. */
	private static S21PacketChunkData waiting;

	private FarSections() {
	}

	/** Keeps {@code packet} if it brings a far chunk, which is no part of the world. */
	public static boolean take(final S21PacketChunkData packet) {
		if (!FarChunks.isFar(packet.getChunkX())) {
			return false;
		}
		// Without sections, it only tells that ViaForge has forgotten the far chunk.
		waiting = packet.getExtractedSize() == 0 ? null : packet;
		return true;
	}

	/** Gives {@code chunk}, which was just received, the sections that came for it. */
	public static void addTo(final Chunk chunk) {
		S21PacketChunkData packet = waiting;
		waiting = null;
		World world = chunk.getWorld();
		if (packet == null || !chunk.isAtLocation(FarChunks.near(packet.getChunkX()), packet.getChunkZ()) || !Heights.isTall(world)) {
			return;
		}
		Chunk far = new Chunk(world, chunk.xPosition, chunk.zPosition);
		far.fillChunk(packet.getExtractedDataBytes(), packet.getExtractedSize(), true);
		ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
		for (int index = 0; index < FarChunks.COUNT; index++) {
			ExtendedBlockStorage received = far.getBlockStorageArray()[index];
			int lowest = FarChunks.section(index) << Sections.BITS;
			if (received != null && Heights.isInside(world, lowest)) {
				sections[Sections.index(world, FarChunks.section(index))] = moved(received, lowest);
			}
		}
		((TallChunk) chunk).versionextra$findHeights();
	}

	private static ExtendedBlockStorage moved(final ExtendedBlockStorage received, final int lowest) {
		ExtendedBlockStorage section = new ExtendedBlockStorage(lowest, received.getSkylightArray() != null);
		section.setData(received.getData());
		section.setBlocklightArray(received.getBlocklightArray());
		section.setSkylightArray(received.getSkylightArray());
		section.removeInvalidBlocks();
		return section;
	}

	/** The place that is meant by {@code pos} if it is one of a block in a far chunk, or {@code null} otherwise. */
	public static BlockPos near(final World world, final BlockPos pos) {
		if (!Heights.isTall(world) || world.isBlockLoaded(pos)) {
			return null;
		}
		BlockPos near = FarChunks.near(pos);
		return world.isBlockLoaded(near) ? near : null;
	}

	/** What a block that is at {@code pos} saved, which also tells its place. */
	public static NBTTagCompound moved(final NBTTagCompound data, final BlockPos pos) {
		NBTTagCompound moved = (NBTTagCompound) data.copy();
		moved.setInteger("x", pos.getX());
		moved.setInteger("y", pos.getY());
		moved.setInteger("z", pos.getZ());
		return moved;
	}
}
