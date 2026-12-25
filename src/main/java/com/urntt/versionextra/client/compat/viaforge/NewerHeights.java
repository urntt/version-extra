package com.urntt.versionextra.client.compat.viaforge;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.client.height.FarChunks;
import com.urntt.versionextra.client.height.ServerHeights;
import com.urntt.versionextra.height.HeightRange;
import com.urntt.versionextra.height.Sections;
import com.viaversion.nbt.tag.CompoundTag;
import com.viaversion.nbt.tag.NumberTag;
import com.viaversion.viabackwards.protocol.v1_17to1_16_4.Protocol1_17To1_16_4;
import com.viaversion.viaversion.api.Via;
import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.api.data.entity.EntityTracker;
import com.viaversion.viaversion.api.minecraft.BlockChangeRecord;
import com.viaversion.viaversion.api.minecraft.BlockPosition;
import com.viaversion.viaversion.api.minecraft.chunks.BaseChunk;
import com.viaversion.viaversion.api.minecraft.chunks.Chunk;
import com.viaversion.viaversion.api.minecraft.chunks.ChunkSection;
import com.viaversion.viaversion.api.protocol.AbstractProtocol;
import com.viaversion.viaversion.api.protocol.packet.PacketWrapper;
import com.viaversion.viaversion.api.protocol.packet.mapping.PacketMapping;
import com.viaversion.viaversion.api.protocol.packet.mapping.PacketMappings;
import com.viaversion.viaversion.api.protocol.remapper.PacketHandler;
import com.viaversion.viaversion.api.type.Types;
import com.viaversion.viaversion.api.type.types.chunk.ChunkType1_16_2;
import com.viaversion.viaversion.api.type.types.chunk.ChunkType1_17;
import com.viaversion.viaversion.protocols.v1_16_1to1_16_2.packet.ClientboundPackets1_16_2;
import com.viaversion.viaversion.protocols.v1_16_4to1_17.packet.ClientboundPackets1_17;
import com.viaversion.viaversion.rewriter.BlockRewriter;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.apache.logging.log4j.LogManager;

/**
 * Lets the client have what newer servers have below 0 and above 255. ViaForge leaves that out where it translates from
 * 1.17, the first version with other heights, to 1.16. This changes just that step: single blocks pass, as positions have
 * room for all heights, and sections of chunks take the way that {@link FarChunks} tells. The mod only uses this class when
 * ViaForge is installed, so this package is the only place that may reference its classes and those of ViaVersion.
 */
public final class NewerHeights {
	private static final int BIOMES_IN_SECTION = 64;
	private static final int BIOMES = 1024;
	/** The bits that a packed place of a section has for its height, and how far up they and those for its x are. */
	private static final int Y_BITS = 20;
	private static final int Z_BITS = 22;

	private final Protocol1_17To1_16_4 protocol;
	private final PacketMappings packets;
	private final BlockRewriter<ClientboundPackets1_17> blocks;

	private NewerHeights(final Protocol1_17To1_16_4 protocol, final PacketMappings packets) {
		this.protocol = protocol;
		this.packets = packets;
		this.blocks = BlockRewriter.for1_14(protocol);
	}

	public static void register() {
		try {
			Protocol1_17To1_16_4 protocol = Via.getManager().getProtocolManager().getProtocol(Protocol1_17To1_16_4.class);
			Field packets = AbstractProtocol.class.getDeclaredField("clientboundMappings");
			packets.setAccessible(true);
			new NewerHeights(protocol, (PacketMappings) packets.get(protocol)).translateMore();
		} catch (ReflectiveOperationException | LinkageError e) {
			LogManager.getLogger(VersionExtraMod.MOD_ID).error("This version of ViaForge does not fit, so newer servers have no blocks below 0"
					+ " and above 255", e);
		}
	}

	private void translateMore() {
		this.protocol.appendClientbound(ClientboundPackets1_17.LOGIN, NewerHeights::startWorld);
		this.protocol.appendClientbound(ClientboundPackets1_17.RESPAWN, NewerHeights::startWorld);
		this.protocol.appendClientbound(ClientboundPackets1_17.FORGET_LEVEL_CHUNK, NewerHeights::forget);
		this.before(ClientboundPackets1_17.LIGHT_UPDATE, ClientboundPackets1_16_2.LIGHT_UPDATE, light -> {
			light(light.user()).remember(light);
			return false;
		});
		this.before(ClientboundPackets1_17.LEVEL_CHUNK, ClientboundPackets1_16_2.LEVEL_CHUNK, this::sendFar);
		this.before(ClientboundPackets1_17.BLOCK_UPDATE, ClientboundPackets1_16_2.BLOCK_UPDATE, this::passBlock);
		this.before(ClientboundPackets1_17.SECTION_BLOCKS_UPDATE, ClientboundPackets1_16_2.SECTION_BLOCKS_UPDATE, this::passBlocks);
		this.before(ClientboundPackets1_17.BLOCK_ENTITY_DATA, ClientboundPackets1_16_2.BLOCK_ENTITY_DATA,
				packet -> isOutside(packet, packet.passthrough(Types.BLOCK_POSITION1_14).y()));
		this.before(ClientboundPackets1_17.BLOCK_DESTRUCTION, ClientboundPackets1_16_2.BLOCK_DESTRUCTION, packet -> {
			packet.passthrough(Types.VAR_INT);
			return isOutside(packet, packet.passthrough(Types.BLOCK_POSITION1_14).y());
		});
	}

	/** Lets {@code own} look at the packets {@code from} first. Those that it says it has translated do not go to ViaForge. */
	private void before(final ClientboundPackets1_17 from, final ClientboundPackets1_16_2 to, final Translation own) {
		PacketHandler theirs = this.packets.mappedPacket(from.state(), from.getId()).handler();
		this.packets.addMapping(from, PacketMapping.of(to, packet -> {
			if (!own.translate(packet)) {
				packet.resetReader();
				theirs.handle(packet);
			}
		}));
	}

	private static FarLight light(final UserConnection connection) {
		if (!connection.has(FarLight.class)) {
			connection.put(new FarLight());
		}
		return connection.get(FarLight.class);
	}

	private static EntityTracker world(final UserConnection connection) {
		return connection.getEntityTracker(Protocol1_17To1_16_4.class);
	}

	private static HeightRange heights(final UserConnection connection) {
		EntityTracker world = world(connection);
		return FarChunks.limit(world.currentMinY(), world.currentMinY() + (world.currentWorldSectionHeight() << Sections.BITS));
	}

	private static void startWorld(final PacketWrapper packet) {
		light(packet.user()).clear();
		ServerHeights.setNewer(heights(packet.user()));
	}

	/** ViaForge keeps some of what is in chunks until the server takes them away. */
	private static void forget(final PacketWrapper packet) {
		packet.resetReader();
		int x = packet.passthrough(Types.INT);
		int z = packet.passthrough(Types.INT);
		if (light(packet.user()).forget(x, z)) {
			PacketWrapper far = PacketWrapper.create(ClientboundPackets1_16_2.FORGET_LEVEL_CHUNK, packet.user());
			far.write(Types.INT, FarChunks.far(x));
			far.write(Types.INT, z);
			far.send(Protocol1_17To1_16_4.class);
		}
	}

	/** Whether {@code packet} is about a block at {@code y} that ViaForge would leave out but the client has room for. */
	private static boolean isOutside(final PacketWrapper packet, final int y) {
		HeightRange heights = heights(packet.user());
		return (y < HeightRange.OLD.bottom() || y >= HeightRange.OLD.top()) && y >= heights.bottom() && y < heights.top();
	}

	private boolean passBlock(final PacketWrapper packet) {
		if (!isOutside(packet, packet.passthrough(Types.BLOCK_POSITION1_14).y())) {
			return false;
		}
		packet.write(Types.VAR_INT, this.protocol.getMappingData().getNewBlockStateId(packet.read(Types.VAR_INT)));
		return true;
	}

	/** Versions before 1.16 have no room for all heights in packets with several blocks, so these get a packet each. */
	private boolean passBlocks(final PacketWrapper packet) {
		long place = packet.passthrough(Types.LONG);
		int lowest = (int) (place << Long.SIZE - Y_BITS >> Long.SIZE - Y_BITS) << Sections.BITS;
		if (!isOutside(packet, lowest)) {
			return false;
		}
		int x = (int) (place >> Y_BITS + Z_BITS) << Sections.BITS;
		int z = (int) (place << Z_BITS >> Y_BITS + Z_BITS) << Sections.BITS;
		packet.passthrough(Types.BOOLEAN);
		for (BlockChangeRecord change : packet.passthrough(Types.VAR_LONG_BLOCK_CHANGE_ARRAY)) {
			PacketWrapper block = PacketWrapper.create(ClientboundPackets1_16_2.BLOCK_UPDATE, packet.user());
			block.write(Types.BLOCK_POSITION1_14, new BlockPosition(x + change.getSectionX(), lowest + change.getSectionY(), z + change.getSectionZ()));
			block.write(Types.VAR_INT, this.protocol.getMappingData().getNewBlockStateId(change.getBlockId()));
			block.send(Protocol1_17To1_16_4.class);
		}
		packet.cancel();
		return true;
	}

	/** Sends the sections of a chunk that ViaForge will leave out ahead of it. */
	private boolean sendFar(final PacketWrapper packet) {
		UserConnection connection = packet.user();
		EntityTracker world = world(connection);
		Chunk chunk = packet.passthrough(new ChunkType1_17(world.currentWorldSectionHeight()));
		int lowest = world.currentMinY() >> Sections.BITS;
		ChunkSection[] sections = new ChunkSection[FarChunks.COUNT];
		int filled = 0;
		for (int index = 0; index < sections.length; index++) {
			int from = FarChunks.section(index) - lowest;
			if (from >= 0 && from < chunk.getSections().length && chunk.getSections()[from] != null) {
				sections[index] = chunk.getSections()[from];
				filled |= 1 << index;
			}
		}
		if (filled == 0) {
			return false;
		}
		PacketWrapper light = PacketWrapper.create(ClientboundPackets1_16_2.LIGHT_UPDATE, connection);
		if (light(connection).write(light, chunk.getX(), chunk.getZ(), lowest)) {
			light.send(Protocol1_17To1_16_4.class);
		}
		int ground = Math.max(-lowest, 0) * BIOMES_IN_SECTION;
		Chunk far = new BaseChunk(FarChunks.far(chunk.getX()), chunk.getZ(), true, false, filled, sections,
				Arrays.copyOfRange(chunk.getBiomeData(), ground, ground + BIOMES), new CompoundTag(), farBlockEntities(chunk));
		this.blocks.handleChunk(far);
		PacketWrapper farPacket = PacketWrapper.create(ClientboundPackets1_16_2.LEVEL_CHUNK, connection);
		farPacket.write(ChunkType1_16_2.TYPE, far);
		farPacket.send(Protocol1_17To1_16_4.class);
		light(connection).setSent(chunk.getX(), chunk.getZ());
		return false;
	}

	/** What the signs, heads, and similar blocks at the new heights of {@code chunk} save, with their places in the far chunk. */
	private static List<CompoundTag> farBlockEntities(final Chunk chunk) {
		List<CompoundTag> moved = new ArrayList<>();
		for (CompoundTag data : chunk.getBlockEntities()) {
			NumberTag x = data.getNumberTag("x");
			NumberTag y = data.getNumberTag("y");
			if (x == null || y == null) {
				continue;
			}
			int index = FarChunks.index(y.asInt() >> Sections.BITS);
			if (index >= 0) {
				CompoundTag copy = data.copy();
				copy.putInt("x", x.asInt() + (FarChunks.far(0) << Sections.BITS));
				copy.putInt("y", (index << Sections.BITS) + (y.asInt() & Sections.SIZE - 1));
				moved.add(copy);
			}
		}
		return moved;
	}

	/** Translates a packet, unless it returns {@code false}. */
	private interface Translation {
		boolean translate(PacketWrapper packet);
	}
}
