package com.urntt.versionextra.client.translated;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.arrow.EntitySpectralArrow;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.client.wind.Gust;
import com.urntt.versionextra.effect.ExtraEffect;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.trident.EntityTrident;
import com.urntt.versionextra.wind.EntityWindCharge;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.item.Item;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Hears from a newer server with urntt/version what ViaVersion and its family cannot tell: which entities, blocks, sounds, and
 * effects are really those that the mod has. The server asks what these are, and then tells of them besides everything else.
 * What the messages consist of is written down in {@code ContentMessage} there.
 */
public final class RealContent {
	private static final String CHANNEL = "version:content";
	/** The form of the messages that the mod understands. It does not answer a server with another one, which then stays silent. */
	private static final int FORMAT = 1;
	private static final int QUESTION = 0;
	private static final int ENTITY = 1;
	private static final int SOUND = 2;
	private static final int EFFECT = 3;
	private static final int EFFECT_GONE = 4;
	private static final int SECTION = 5;
	private static final int CHANGE = 6;
	private static final int MUSIC = 7;
	private static final int GUSTS = 8;
	private static final int LONGEST_NAME = 32767;
	private static final int SECTION_BLOCKS = 4096;
	private static final String TRIDENT = "trident";
	private static final String SPECTRAL_ARROW = "spectral_arrow";
	private static final String WIND_CHARGE = "wind_charge";
	private static final String BREEZE_WIND_CHARGE = "breeze_wind_charge";
	private static final String SONG = "music_disc.";
	private static final String DISC = "music_disc_";
	private static final String SOUNDS_FILE = "/assets/version-extra/sounds.json";
	/** The game's event for a jukebox that starts to play the item with a number. */
	private static final int RECORD_EVENT = 1005;
	/** The one for a block that somebody breaks, whose data has the block's number in its lowest bits. */
	private static final int BREAK_EVENT = 2001;
	private static final int BLOCK_NUMBER = 4095;
	private static final Logger LOGGER = LogManager.getLogger(VersionExtraMod.MOD_ID);

	private final Minecraft client = Minecraft.getMinecraft();
	private final RealBlocks blocks = new RealBlocks();

	private RealContent() {
	}

	public static void register() {
		NetworkRegistry.INSTANCE.newEventDrivenChannel(CHANNEL).register(new RealContent());
	}

	/**
	 * The number that belongs to one of the game's events, for example the block that breaks. That is still in the world
	 * then, so it is known whether it is one of the mod's, which a server that has none cannot tell.
	 */
	public static int dataOfEvent(final int event, final BlockPos pos, final int told) {
		WorldClient world = Minecraft.getMinecraft().theWorld;
		if (event != BREAK_EVENT || world == null || ExtraBlocks.all().containsValue(Block.getBlockById(told & BLOCK_NUMBER))) {
			return told;
		}
		IBlockState state = world.getBlockState(pos);
		return ExtraBlocks.all().containsValue(state.getBlock()) ? Block.getStateId(state) : told;
	}

	/** Fired on a network thread. The game handles its own packets in the same queue, so all keep their order, and it reports what fails there. */
	@SubscribeEvent
	public void onMessage(final FMLNetworkEvent.ClientCustomPacketEvent event) {
		try {
			Consumer<WorldClient> action = this.read(new PacketBuffer(event.packet.payload()));
			this.client.addScheduledTask(() -> {
				if (this.client.theWorld != null) {
					action.accept(this.client.theWorld);
				}
			});
		} catch (RuntimeException e) {
			LOGGER.warn("Ignored a malformed message about the server's content", e);
		}
	}

	private Consumer<WorldClient> read(final PacketBuffer buffer) {
		int kind = buffer.readByte();
		switch (kind) {
			case QUESTION:
				int format = buffer.readVarIntFromBuffer();
				return world -> {
					if (format == FORMAT) {
						this.client.getNetHandler().addToSendQueue(new C17PacketCustomPayload(CHANNEL, answer()));
					}
				};
			case ENTITY:
				return this.readEntity(buffer);
			case SOUND:
				return this.readSound(buffer);
			case EFFECT:
				return readEffect(buffer);
			case EFFECT_GONE:
				int entity = buffer.readVarIntFromBuffer();
				String name = buffer.readStringFromBuffer(LONGEST_NAME);
				return world -> withEffect(world, entity, name, (living, effect) -> living.removePotionEffectClient(effect.id));
			case SECTION:
				return this.readSection(buffer);
			case CHANGE:
				BlockPos changed = readPosition(buffer);
				String block = buffer.readStringFromBuffer(LONGEST_NAME);
				return world -> this.blocks.change(world, changed, block);
			case MUSIC:
				BlockPos jukebox = readPosition(buffer);
				Item disc = discOf(buffer.readStringFromBuffer(LONGEST_NAME));
				return world -> playDisc(world, jukebox, disc);
			case GUSTS:
				Vec3 center = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
				boolean areMany = buffer.readBoolean();
				return world -> Gust.start(world, center, areMany);
			default:
				throw new IllegalArgumentException("There is no message of the kind " + kind);
		}
	}

	private static BlockPos readPosition(final PacketBuffer buffer) {
		return new BlockPos(buffer.readInt(), buffer.readInt(), buffer.readInt());
	}

	/** The disc with the song that the newer game's sound event {@code name} plays, or {@code null}. */
	private static Item discOf(final String name) {
		return name.startsWith(SONG) ? ExtraItems.all().get(DISC + name.substring(SONG.length())) : null;
	}

	/** Plays the music as a jukebox does, which also looks for it first ({@code DiscMusic}). Without a {@code disc}, the jukebox stops. */
	private static void playDisc(final WorldClient world, final BlockPos pos, final Item disc) {
		world.playAuxSFX(RECORD_EVENT, pos, disc == null ? 0 : Item.getIdFromItem(disc));
	}

	/** What the mod has, as the newer game calls it: entities, sounds, effects, and blocks. */
	private static PacketBuffer answer() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		writeNames(buffer, Arrays.asList(TRIDENT, SPECTRAL_ARROW, WIND_CHARGE, BREEZE_WIND_CHARGE));
		writeNames(buffer, sounds());
		writeNames(buffer, ExtraEffect.all().stream().map(ExtraEffect::newerName).collect(Collectors.toList()));
		writeNames(buffer, RealBlocks.names());
		return buffer;
	}

	private static void writeNames(final PacketBuffer buffer, final List<String> names) {
		buffer.writeVarIntToBuffer(names.size());
		names.forEach(buffer::writeString);
	}

	/** The mod's sound events have the names of the newer game's. */
	private static List<String> sounds() {
		try (InputStream file = RealContent.class.getResourceAsStream(SOUNDS_FILE);
				InputStreamReader reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
			JsonObject events = new JsonParser().parse(reader).getAsJsonObject();
			return events.entrySet().stream().map(Map.Entry::getKey).collect(Collectors.toList());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private Consumer<WorldClient> readEntity(final PacketBuffer buffer) {
		int number = buffer.readVarIntFromBuffer();
		String type = buffer.readStringFromBuffer(LONGEST_NAME);
		int owner = buffer.readVarIntFromBuffer();
		double x = buffer.readDouble();
		double y = buffer.readDouble();
		double z = buffer.readDouble();
		float yaw = buffer.readFloat();
		float pitch = buffer.readFloat();
		double motionX = buffer.readDouble();
		double motionY = buffer.readDouble();
		double motionZ = buffer.readDouble();
		int loyalty = buffer.readByte();
		boolean isGlinting = buffer.readBoolean();
		String block = buffer.readStringFromBuffer(LONGEST_NAME);
		return world -> {
			Entity entity = this.create(world, type, owner, loyalty, isGlinting, block);
			if (entity != null) {
				entity.setLocationAndAngles(x, y, z, yaw, pitch);
				entity.motionX = motionX;
				entity.motionY = motionY;
				entity.motionZ = motionZ;
				OriginalEntities.show(world, number, entity);
			}
		};
	}

	private Entity create(final WorldClient world, final String type, final int owner, final int loyalty, final boolean isGlinting,
			final String block) {
		switch (type) {
			case TRIDENT:
				return EntityTrident.seen(world, owner, loyalty, isGlinting);
			case SPECTRAL_ARROW:
				EntitySpectralArrow arrow = new EntitySpectralArrow(world);
				arrow.setThrower(world.getEntityByID(owner));
				return arrow;
			case WIND_CHARGE:
			case BREEZE_WIND_CHARGE:
				return new EntityWindCharge(world);
			default:
				IBlockState state = this.blocks.find(block);
				return state == null ? null : new EntityFallingBlock(world, 0.0, 0.0, 0.0, state);
		}
	}

	private Consumer<WorldClient> readSound(final PacketBuffer buffer) {
		String name = buffer.readStringFromBuffer(LONGEST_NAME);
		double x = buffer.readDouble();
		double y = buffer.readDouble();
		double z = buffer.readDouble();
		float volume = buffer.readFloat();
		float pitch = buffer.readFloat();
		Item disc = discOf(name);
		return world -> {
			if (disc == null) {
				world.playSound(x, y, z, VersionExtraMod.MOD_ID + ":" + name, volume, pitch, false);
			} else {
				playDisc(world, new BlockPos(x, y, z), disc);
			}
		};
	}

	private static Consumer<WorldClient> readEffect(final PacketBuffer buffer) {
		int entity = buffer.readVarIntFromBuffer();
		String name = buffer.readStringFromBuffer(LONGEST_NAME);
		int amplifier = buffer.readVarIntFromBuffer();
		int duration = buffer.readVarIntFromBuffer();
		boolean isAmbient = buffer.readBoolean();
		boolean isVisible = buffer.readBoolean();
		return world -> withEffect(world, entity, name, (living, effect) -> living.addPotionEffect(
				new PotionEffect(effect.id, duration < 0 ? Integer.MAX_VALUE : duration, amplifier, isAmbient, isVisible)));
	}

	private static void withEffect(final WorldClient world, final int number, final String name,
			final BiConsumer<EntityLivingBase, ExtraEffect> action) {
		Entity entity = world.getEntityByID(number);
		if (entity instanceof EntityLivingBase) {
			ExtraEffect.all().stream().filter(effect -> effect.newerName().equals(name)).forEach(effect -> action.accept((EntityLivingBase) entity, effect));
		}
	}

	private Consumer<WorldClient> readSection(final PacketBuffer buffer) {
		int x = buffer.readInt();
		int y = buffer.readInt();
		int z = buffer.readInt();
		int names = buffer.readVarIntFromBuffer();
		if (names < 0 || names > SECTION_BLOCKS) {
			throw new IllegalArgumentException("A section cannot have " + names + " kinds of blocks");
		}
		List<String> palette = new ArrayList<>();
		for (int index = 0; index < names; index++) {
			palette.add(buffer.readStringFromBuffer(LONGEST_NAME));
		}
		int length = buffer.readVarIntFromBuffer();
		if (length < 0 || length > 2 * SECTION_BLOCKS) {
			throw new IllegalArgumentException("A section cannot have " + length / 2 + " runs of blocks");
		}
		int[] runs = new int[length];
		for (int index = 0; index < length; index++) {
			runs[index] = buffer.readVarIntFromBuffer();
			boolean isKind = index % 2 == 0;
			if (runs[index] < 0 || isKind && runs[index] > names) {
				throw new IllegalArgumentException("A section with " + names + " kinds of blocks cannot have a run with " + runs[index]);
			}
		}
		return world -> this.blocks.fill(world, x, y, z, palette, runs);
	}
}
