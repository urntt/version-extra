package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.GROUND;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.waitForAnswer;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.arrow.EntitySpectralArrow;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.client.translated.RealContent;
import com.urntt.versionextra.effect.ExtraEffect;
import com.urntt.versionextra.trident.EntityTrident;
import com.urntt.versionextra.wind.EntityWindCharge;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.network.play.server.S28PacketEffect;
import net.minecraft.network.play.server.S0EPacketSpawnObject;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.network.play.server.S3BPacketScoreboardObjective;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.IScoreObjectiveCriteria;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.internal.FMLProxyPacket;

/**
 * What the client makes of a newer server's messages about content that ViaVersion cannot translate. The world's own
 * server stands in for that one and sends the bytes that the test of urntt/version has as well
 * ({@code VersionOlderClientGameTest}).
 */
final class VersionExtraServerContentGameTest implements ClientGameTest {
	private static final String CHANNEL = "version:content";
	private static final int MOVE_TICKS = 9;
	/** The number of the entity in the messages. */
	private static final int NUMBER = 300;
	private static final int FAR = 0xffff;
	/** That of whoever has shot it. */
	private static final int OWNER = 301;
	private static final int SHULKER_BULLET = 67;
	private static final int WITHER_SKULL = 66;
	private static final String POSITION = " 3ff8000000000000 4034000000000000 3fd0000000000000 ";
	private static final String NO_MOTION = "0000000000000000 0000000000000000 0000000000000000";
	private static final String SEEN = POSITION + "42b40000 c2340000 " + NO_MOTION + " 00 00 ";
	private static final int CONTENT_KINDS = 4;

	private static int told;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runCommand("gamerule doMobSpawning false");
		checkQuestion(context);
		checkEntities(context);
		checkEffects(context);
		checkSounds(context);
		checkBlocks(context);
		checkBreaking(context);
		checkWhatMakesNoSense(context);
		context.leaveWorld();
	}

	/**
	 * Lets the server send the client a message: hexadecimal numbers, and names in quotation marks, which start with their
	 * length. Then waits for a packet of the game that comes right behind it.
	 */
	private static void tell(final ClientGameTestContext context, final String... messages) {
		String last = "told" + ++told;
		context.runOnServer(server -> {
			for (String message : messages) {
				player(server).playerNetServerHandler.sendPacket(new S3FPacketCustomPayload(CHANNEL, new PacketBuffer(bytes(message))));
			}
			ScoreObjective objective = new ScoreObjective(new Scoreboard(), last, IScoreObjectiveCriteria.DUMMY);
			player(server).playerNetServerHandler.sendPacket(new S3BPacketScoreboardObjective(objective, 0));
		});
		context.waitFor("the client to be told", client -> client.theWorld.getScoreboard().getObjective(last) != null);
	}

	private static ByteBuf bytes(final String message) {
		ByteBuf bytes = Unpooled.buffer();
		String[] parts = message.split("'", -1);
		for (int part = 0; part < parts.length; part++) {
			if (part % 2 == 1) {
				bytes.writeByte(parts[part].length()).writeBytes(parts[part].getBytes(StandardCharsets.UTF_8));
			} else {
				String numbers = parts[part].replace(" ", "");
				for (int index = 0; index < numbers.length(); index += 2) {
					bytes.writeByte(Integer.parseInt(numbers.substring(index, index + 2), 16));
				}
			}
		}
		return bytes;
	}

	/** {@code number} in as many bytes as it needs, as packets have it. */
	private static String number(final int number) {
		return number < 128 ? String.format("%02x", number) : String.format("%02x", number & 127 | 128) + number(number >> 7);
	}

	/** The client says what it has, once a server asks that it understands. */
	private static void checkQuestion(final ClientGameTestContext context) {
		List<ByteBuf> answers = new CopyOnWriteArrayList<>();
		context.runOnServer(server -> player(server).playerNetServerHandler.netManager.channel().pipeline().addFirst("content answers", new ChannelDuplexHandler() {
			@Override
			public void channelRead(final ChannelHandlerContext channel, final Object packet) throws Exception {
				if (packet instanceof C17PacketCustomPayload && ((C17PacketCustomPayload) packet).getChannelName().equals(CHANNEL)) {
					answers.add(((C17PacketCustomPayload) packet).getBufferData().copy());
				} else if (packet instanceof FMLProxyPacket && ((FMLProxyPacket) packet).channel().equals(CHANNEL)) {
					answers.add(((FMLProxyPacket) packet).payload().copy());
				}
				super.channelRead(channel, packet);
			}
		}));
		tell(context, "00 02");
		tell(context, "00 01");
		context.waitFor("an answer", client -> !answers.isEmpty());
		waitForAnswer(context, MOVE_TICKS);
		check(answers.size() == 1, "the client should only answer the server whose messages it understands, but answered " + answers.size() + " times");
		PacketBuffer answer = new PacketBuffer(answers.get(0));
		List<List<String>> content = new ArrayList<>();
		for (int kind = 0; kind < CONTENT_KINDS; kind++) {
			List<String> names = new ArrayList<>();
			for (int count = answer.readVarIntFromBuffer(); count > 0; count--) {
				names.add(answer.readStringFromBuffer(100));
			}
			content.add(names);
		}
		LOGGER.info("What the client says it has: {}", content);
		check(answer.readableBytes() == 0, "the answer should have four lists");
		check(String.join(" ", content.get(0)).equals("trident spectral_arrow wind_charge breeze_wind_charge"), "the entities are " + content.get(0));
		check(content.get(1).contains("item.trident.throw") && content.get(1).contains("music_disc.pigstep") && !content.get(1).contains("random.bow"),
				"the sounds are " + content.get(1));
		check(content.get(2).size() == ExtraEffect.all().size() && content.get(2).contains("oozing") && content.get(2).contains("wind_charged"),
				"the effects are " + content.get(2));
		check(content.get(3).contains("barrel") && content.get(3).contains("red_concrete") && content.get(3).contains("light_gray_glazed_terracotta")
				&& !content.get(3).contains("concrete") && !content.get(3).contains("stone"), "the blocks are " + content.get(3));
	}

	private static void checkEntities(final ClientGameTestContext context) {
		tell(context, "01 ac02 'trident' ffffffff0f" + POSITION + "42b40000 c2340000 3fe0000000000000 0000000000000000 bff0000000000000 03 01 ''");
		context.waitTicks(2);
		checkEntity(context, EntityTrident.class, trident -> check(trident.isGlinting() && Internals.get(trident, EntityTrident.class, "loyalty").equals(3)
				&& trident.posX > 1.5 && trident.posZ < 0.25, "the trident should shimmer, have Loyalty III, and fly north-east"));
		tell(context, "01 ac02 'wind_charge' ffffffff0f" + SEEN + "''");
		checkEntity(context, EntityWindCharge.class, charge -> check(charge.posX == 1.5 && charge.posY == 20.0 && charge.posZ == 0.25, "the wind charge should hover"));
		tell(context, "01 ac02 'breeze_wind_charge' ffffffff0f" + SEEN + "''");
		checkEntity(context, EntityWindCharge.class, charge -> check(charge.posX == 1.5 && charge.posY == 20.0 && charge.posZ == 0.25, "the wind charge should hover"));
		int self = context.computeOnClient(client -> client.thePlayer.getEntityId());
		tell(context, "01 ac02 'spectral_arrow' " + number(self) + SEEN + "''");
		checkEntity(context, EntitySpectralArrow.class, arrow -> check(arrow.shootingEntity == Minecraft.getMinecraft().thePlayer, "the arrow should be the player's"));
		tell(context, "01 ac02 'falling_block' ffffffff0f" + SEEN + "'minecraft:barrel[facing=east,open=true]'");
		checkEntity(context, EntityFallingBlock.class, block -> check(block.getBlock().toString().equals("version-extra:barrel[facing=east,open=true]"),
				"the falling block is " + block.getBlock()));
		tell(context, "01 ac02 'falling_block' ffffffff0f" + SEEN + "'minecraft:sculk'");
		checkEntity(context, EntityFallingBlock.class, block -> check(block.getBlock().getBlock() == ExtraBlocks.all().get("barrel"),
				"a block that the mod lacks should change nothing"));
		checkMoves(context);
		checkNumberUsedAgain(context);
		checkWindCharges(context);
		context.runOnClient(client -> client.theWorld.removeEntityFromWorld(NUMBER));
	}

	private static <T extends Entity> void checkEntity(final ClientGameTestContext context, final Class<T> type, final Consumer<T> more) {
		context.runOnClient(client -> {
			Entity entity = client.theWorld.getEntityByID(NUMBER);
			check(type.isInstance(entity), "the entity should be a " + type.getSimpleName() + ", but is " + entity);
			check(client.theWorld.loadedEntityList.stream().filter(other -> other.getEntityId() == NUMBER).count() == 1, "the entity should be there once");
			LOGGER.info("The client shows {} at {} {} {}", type.getSimpleName(), entity.posX, entity.posY, entity.posZ);
			more.accept(type.cast(entity));
		});
	}

	/** An entity that the client knows as another one goes on to where the server says. */
	private static void checkMoves(final ClientGameTestContext context) {
		int number = context.computeOnServer(server -> {
			EntityPig pig = new EntityPig(world(server));
			// Does not walk away. As it never lands either, the server tells how far it moves and not where it is.
			pig.setNoAI(true);
			pig.setPosition(3.5, GROUND, 3.5);
			world(server).spawnEntityInWorld(pig);
			return pig.getEntityId();
		});
		context.waitFor("the pig", client -> client.theWorld.getEntityByID(number) instanceof EntityPig);
		tell(context, "01 " + number(number) + " 'falling_block' ffffffff0f 400c000000000000 4010000000000000 400c000000000000 00000000 00000000 " + NO_MOTION
				+ " 00 00 'minecraft:red_concrete'");
		context.runOnServer(server -> world(server).getEntityByID(number).setPosition(5.5, GROUND + 2.0, 3.5));
		waitForAnswer(context, MOVE_TICKS);
		context.runOnClient(client -> {
			Entity entity = client.theWorld.getEntityByID(number);
			LOGGER.info("The entity in place of a pig that has moved to 5.5 is {}", entity);
			check(entity instanceof EntityFallingBlock && Math.abs(entity.posX - 5.5) < 0.1, "the entity should be where the server has moved it, but is " + entity);
		});
		context.runOnServer(server -> world(server).getEntityByID(number).setDead());
		context.waitFor("the end of the entity", client -> client.theWorld.getEntityByID(number) == null);
	}

	/** Without a word from the server, only what may be a wind charge can turn out to be one, and not what has got its number on another server. */
	private static void checkNumberUsedAgain(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			EntityPig pig = new EntityPig(client.theWorld);
			pig.setEntityId(NUMBER);
			client.getNetHandler().handleSpawnObject(new S0EPacketSpawnObject(pig, SHULKER_BULLET, 0));
			client.theWorld.addEntityToWorld(NUMBER, pig);
			client.getNetHandler().handleEntityVelocity(new S12PacketEntityVelocity(NUMBER, 1.0, 0.0, 0.0));
			Entity entity = client.theWorld.getEntityByID(NUMBER);
			LOGGER.info("The pig with the number of an earlier shulker bullet is {}", entity);
			check(entity == pig, "a pig should not become a wind charge, but is " + entity);
			client.theWorld.removeEntityFromWorld(NUMBER);
		});
	}

	/** What ViaRewind makes of wind charges: shulker bullets in older releases, wither skulls in newer ones. */
	private static void checkWindCharges(final ClientGameTestContext context) {
		String seen = "";
		for (int type : new int[] {SHULKER_BULLET, WITHER_SKULL}) {
			seen += type + ": ";
			seen += appear(context, type, null, 0.7, 0.7) + " ";
			seen += appear(context, type, EntityPig::new, 1.5, 1.5) + " ";
			// Bullets and skulls that get faster on their way.
			seen += appear(context, type, null, 0.15, 1.0) + " ";
			seen += appear(context, type, EntityPig::new, 0.1, 1.0) + " ";
		}
		// A skull that has been on its way for a while when the player gets there.
		seen += appear(context, WITHER_SKULL, EntityWither::new, 1.5, 1.5);
		LOGGER.info("What shulker bullets and wither skulls are: {}", seen);
		check(seen.equals("67: EntityWindCharge EntityWindCharge nothing nothing 66: EntityWindCharge EntityWindCharge EntityWitherSkull EntityWitherSkull EntityWitherSkull"),
				"only what starts fast and is not a wither's should be a wind charge, but they are " + seen);
	}

	/** Tells the client of an entity as ViaRewind does, which sends the speed on its own if there is no {@code owner}, and then of its {@code later} speed. */
	private static String appear(final ClientGameTestContext context, final int type, final Function<World, Entity> owner, final double first,
			final double later) {
		context.runOnClient(client -> {
			EntityPig told = new EntityPig(client.theWorld);
			told.setEntityId(NUMBER);
			told.setPosition(3.5, GROUND + 3.0, 3.5);
			told.motionY = first;
			if (owner == null) {
				client.getNetHandler().handleSpawnObject(new S0EPacketSpawnObject(told, type, 0));
				client.getNetHandler().handleEntityVelocity(new S12PacketEntityVelocity(NUMBER, 0.0, first, 0.0));
			} else {
				client.theWorld.addEntityToWorld(OWNER, owner.apply(client.theWorld));
				client.getNetHandler().handleSpawnObject(new S0EPacketSpawnObject(told, type, OWNER));
			}
		});
		context.waitTicks(MOVE_TICKS);
		return context.computeOnClient(client -> {
			client.getNetHandler().handleEntityVelocity(new S12PacketEntityVelocity(NUMBER, 0.0, later, 0.0));
			Entity entity = client.theWorld.getEntityByID(NUMBER);
			client.theWorld.removeEntityFromWorld(NUMBER);
			client.theWorld.removeEntityFromWorld(OWNER);
			return entity == null ? "nothing" : entity.getClass().getSimpleName();
		});
	}

	private static void checkEffects(final ClientGameTestContext context) {
		context.runOnClient(client -> client.theWorld.addEntityToWorld(NUMBER, new EntityPig(client.theWorld)));
		tell(context, "03 ac02 'oozing' 01 ffffffff0f 01 00");
		String effect = context.computeOnClient(client -> ((EntityPig) client.theWorld.getEntityByID(NUMBER)).getActivePotionEffects().stream()
				.map(VersionExtraServerContentGameTest::describe).reduce("", String::concat));
		LOGGER.info("The effect that the pig has: {}", effect);
		check(effect.equals("oozing 1 true true false"), "the pig should have Oozing II without end, but has " + effect);
		tell(context, "03 ac02 'no_such_effect' 01 01 01 00", "04 ac02 'oozing'");
		check(context.computeOnClient(client -> ((EntityPig) client.theWorld.getEntityByID(NUMBER)).getActivePotionEffects().isEmpty()), "the effect should be over");
		context.runOnClient(client -> client.theWorld.removeEntityFromWorld(NUMBER));
	}

	private static String describe(final PotionEffect effect) {
		String name = ExtraEffect.all().stream().filter(extra -> extra.id == effect.getPotionID()).map(ExtraEffect::newerName).findFirst().orElse("another");
		return name + " " + effect.getAmplifier() + " " + (effect.getDuration() > Integer.MAX_VALUE - 1000) + " " + effect.getIsAmbient() + " " + effect.getIsShowParticles();
	}

	private static void checkSounds(final ClientGameTestContext context) {
		PlayedSounds.take(context);
		tell(context, "02 'item.trident.throw'" + POSITION + "3f000000 40000000");
		List<ISound> played = PlayedSounds.take(context);
		check(played.size() == 1, "one sound should be played, not " + played.size());
		ISound sound = played.get(0);
		LOGGER.info("The client plays {} at {} {} {}", sound.getSoundLocation(), sound.getXPosF(), sound.getYPosF(), sound.getZPosF());
		check(sound.getSoundLocation().getResourcePath().equals("item.trident.throw") && sound.getXPosF() == 1.5F && sound.getYPosF() == 20.0F
				&& sound.getZPosF() == 0.25F, "the sound should be the server's");
		context.runOnClient(client -> client.effectRenderer.clearEffects(client.theWorld));
		tell(context, "08" + POSITION + "00");
		context.waitFor("the gusts", client -> !client.effectRenderer.getStatistics().trim().equals("0"));

		BlockPos jukebox = new BlockPos(-1, 20, 3);
		tell(context, "07 ffffffff 00000014 00000003 'music_disc.pigstep'");
		String title = context.computeOnClient(client -> (String) Internals.get(client.ingameGUI, GuiIngame.class, "recordPlaying"));
		LOGGER.info("The client says: {}", title);
		check(title.contains("Lena Raine - Pigstep"), "the client should say what the jukebox plays, not " + title);
		// The test has no music file, so this stands for what plays there.
		context.runOnClient(client -> jukeboxes(client).put(jukebox, PositionedSoundRecord.create(new ResourceLocation("random.click"))));
		tell(context, "07 ffffffff 00000014 00000003 ''");
		check(context.computeOnClient(client -> !jukeboxes(client).containsKey(jukebox)), "the jukebox should be silent");
	}

	@SuppressWarnings("unchecked")
	private static Map<BlockPos, ISound> jukeboxes(final Minecraft client) {
		return (Map<BlockPos, ISound>) Internals.get(client.renderGlobal, RenderGlobal.class, "mapSoundPositions");
	}

	private static void checkBlocks(final ClientGameTestContext context) {
		tell(context, "05 ffffffff 00000001 00000002 02 'minecraft:barrel[facing=up,open=false]' 'minecraft:red_concrete'"
				+ " 0a 01 01 00 d604 02 01 00 a71b 02 01");
		checkBlock(context, new BlockPos(-16, 16, 32), "version-extra:barrel[facing=up,open=false]");
		checkBlock(context, new BlockPos(-15, 16, 32), "minecraft:air");
		checkBlock(context, new BlockPos(-9, 18, 37), "version-extra:concrete[color=red]");
		checkBlock(context, new BlockPos(-1, 31, 47), "version-extra:concrete[color=red]");
		checkBlock(context, new BlockPos(-2, 31, 47), "minecraft:air");
		tell(context, "06 ffffffff 00000014 00000003 'minecraft:campfire[facing=east,lit=true]'");
		checkBlock(context, new BlockPos(-1, 20, 3), "version-extra:campfire[facing=east,lit=true]");
		// Water in blocks, for example, is something that 1.8.9 does not know.
		tell(context, "06 ffffffff 00000014 00000003 'minecraft:campfire[facing=west,lit=false,signal_fire=true,waterlogged=true]'");
		checkBlock(context, new BlockPos(-1, 20, 3), "version-extra:campfire[facing=west,lit=false]");
		// Blocks that the mod lacks, that are too far away, or too high for the world.
		tell(context, "06 ffffffff 00000014 00000003 'minecraft:sculk'", "06 000fffff 00000014 00000003 'minecraft:barrel'",
				"06 ffffffff 00001000 00000003 'minecraft:barrel'", "05 ffffffff 00000100 00000002 01 'minecraft:barrel' 02 01 8020",
				"05 0000ffff 00000001 00000002 01 'minecraft:barrel' 02 01 8020");
		checkBlock(context, new BlockPos(-1, 20, 3), "version-extra:campfire[facing=west,lit=false]");
		check(context.computeOnClient(client -> Arrays.stream(client.theWorld.getChunkFromChunkCoords(FAR, 0).getBlockStorageArray()).allMatch(Objects::isNull)),
				"the chunk that stands for all that are too far away should stay empty");
	}

	private static void checkBlock(final ClientGameTestContext context, final BlockPos pos, final String expected) {
		String found = context.computeOnClient(client -> client.theWorld.getBlockState(pos).toString());
		LOGGER.info("The client has {} at {}", found, pos);
		check(found.equals(expected), "the client should have " + expected + " at " + pos + ", not " + found);
	}

	/** The server tells of a broken block as what ViaVersion makes of it. The client still has the real one then. */
	private static void checkBreaking(final ClientGameTestContext context) {
		BlockPos mine = new BlockPos(-1, 20, 3);
		BlockPos none = new BlockPos(-1, 25, 3);
		context.runOnClient(client -> {
			int stone = Block.getStateId(Blocks.stone.getDefaultState());
			IBlockState campfire = client.theWorld.getBlockState(mine);
			check(new S28PacketEffect(2001, mine, stone, false).getSoundData() == Block.getStateId(campfire), "the mod's block should break as such");
			check(new S28PacketEffect(2001, none, stone, false).getSoundData() == stone, "another block should break as the server says");
			check(RealContent.dataOfEvent(1005, mine, stone) == stone, "other events should stay as they are");
		});
	}

	private static void checkWhatMakesNoSense(final ClientGameTestContext context) {
		LogWatch.expect("^Ignored a malformed message about the server's content");
		tell(context, "63", "", "01 ac02 'tri", "05 ffffffff 00000001 00000002 ffffffff0f", "05 ffffffff 00000001 00000002 01 'minecraft:barrel' 02 05 01",
				"06 ffffffff 00000014 00000003 'minecraft:barrel[facing'", "03 ac02 'oozing' 01 01 01 00");
		tell(context, "06 ffffffff 00000014 00000003 'minecraft:barrel[facing=south,open=true]'");
		checkBlock(context, new BlockPos(-1, 20, 3), "version-extra:barrel[facing=south,open=true]");
		check(context.computeOnClient(client -> client.theWorld != null && client.currentScreen == null), "the player should still be in the world");
	}
}
