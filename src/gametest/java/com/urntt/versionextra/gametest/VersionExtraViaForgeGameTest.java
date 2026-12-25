package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;

import com.urntt.versionextra.height.HeightRange;
import com.urntt.versionextra.height.Heights;
import java.io.File;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBanner;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Loader;

/**
 * With ViaForge, the player sees all heights of a newer server's worlds. The test joins Mojang's server of a newer version,
 * which the build downloads for {@code -PviaForgeRuntime=true}. Its flat world begins at -64, so the player is far below 0.
 */
final class VersionExtraViaForgeGameTest implements ClientGameTest {
	private static final String VIAFORGE = "viaforge";
	/** The system properties that the build sets, with the path of the newer server and that of a Java for it. */
	private static final String SERVER_PROPERTY = "version-extra.gametest.newerServer";
	private static final String JAVA_PROPERTY = "version-extra.gametest.newerJava";
	/** The newer server's version, in ViaForge's list. */
	private static final String SERVER_VERSION = "1.21.11";
	private static final String OWN_VERSION = "1.8.x";
	private static final int SETTLE_TICKS = 20;
	/** Where the player stands on the grass of the flat world, and high above. */
	private static final double GROUND = -60.0;
	private static final double HIGH = 301.0;
	private static final int X = 5;
	private static final int Z = 5;
	private static final int[] HEIGHTS = {-64, -63, -61, -60, -40, -1, 0, 15, 16, 100, 255, 256, 300, 319};
	private static final String SEEN = "-64:bedrock -63:dirt -61:grass -60:air -40:wool14 -1:stone 0:glass 15:gold_block 16:iron_block 100:wool5"
			+ " 255:stone 256:glass 300:wool11 319:glowstone ";

	@Override
	public void run(final ClientGameTestContext context) {
		if (!Loader.isModLoaded(VIAFORGE)) {
			return;
		}
		File directory = context.computeOnClient(client -> client.mcDataDir);
		String jar = System.getProperty(SERVER_PROPERTY);
		check(jar != null && new File(jar).isFile(), "the newer server should have been downloaded, was " + jar);
		context.runOnClient(client -> ViaForgeConnections.chooseVersion(SERVER_VERSION));
		try (DedicatedServer server = DedicatedServer.start(directory, "server-newer", new File(jar), new File(System.getProperty(JAVA_PROPERTY)))) {
			context.joinServer(server.address());
			String player = context.computeOnClient(client -> client.thePlayer.getName());
			server.run("gamemode creative " + player, "game mode");
			goTo(context, server, X + 1.5, GROUND);
			checkHeights(context, HeightRange.NEWER);
			checkStanding(context, server, player);
			build(server);
			context.waitFor("the last change", client -> name(client.theWorld, new BlockPos(X, 319, Z)).equals("glowstone"));
			checkBlocks(context, "that change");
			checkManyChanges(context, server);
			placeBlockEntities(server);
			context.waitFor("the last sign", client -> client.theWorld.getTileEntity(new BlockPos(3, 290, 8)) instanceof TileEntitySign);
			context.waitTicks(SETTLE_TICKS);
			checkBlockEntities(context, "placed");

			context.leaveServer();
			context.joinServer(server.address());
			goTo(context, server, X + 1.5, GROUND);
			context.waitTicks(SETTLE_TICKS);
			checkHeights(context, HeightRange.NEWER);
			checkBlocks(context, "of a received chunk");
			checkBlockEntities(context, "received");
			checkLight(context);
			context.runOnClient(client -> client.thePlayer.rotationYaw = 90.0F);
			context.takeScreenshot("version-extra-newer-server");
			checkBuilding(context, server);
			checkAbove(context, server);
			checkFarAway(context, server);
			checkOtherWorld(context, server, player);
			context.leaveServer();
			server.checkNoErrors();
		}
		context.runOnClient(client -> ViaForgeConnections.chooseVersion(OWN_VERSION));
	}

	private static void checkHeights(final ClientGameTestContext context, final HeightRange expected) {
		String heights = context.computeOnClient(client -> Heights.bottom(client.theWorld) + " to " + (Heights.top(client.theWorld) - 1));
		LOGGER.info("On the newer server, the world goes from {}", heights);
		check(heights.equals(expected.toString()), "the heights should be " + expected + ", not " + heights);
	}

	/** The player does not fall through the ground that only the newer server has there. */
	private static void checkStanding(final ClientGameTestContext context, final DedicatedServer server, final String player) {
		context.waitTicks(2 * SETTLE_TICKS);
		context.runOnClient(client -> check(client.thePlayer.posY == GROUND && client.thePlayer.onGround,
				"the player should stand on the ground at " + GROUND + ", not at " + client.thePlayer.posY));
		server.run("data get entity " + player + " Pos[1]", player + " has the following entity data: " + GROUND + "d");
	}

	private static void build(final DedicatedServer server) {
		String[] blocks = {"-40 red_wool", "-1 stone", "0 glass", "15 gold_block", "16 iron_block", "100 lime_wool", "255 stone", "256 glass",
				"300 blue_wool", "319 glowstone"};
		for (String block : blocks) {
			int space = block.indexOf(' ');
			server.run("setblock " + X + " " + block.substring(0, space) + " " + Z + block.substring(space), "Changed the block");
		}
	}

	private static void checkBlocks(final ClientGameTestContext context, final String when) {
		String seen = context.computeOnClient(client -> {
			StringBuilder text = new StringBuilder();
			for (int y : HEIGHTS) {
				text.append(y).append(':').append(name(client.theWorld, new BlockPos(X, y, Z))).append(' ');
			}
			return text.toString();
		});
		LOGGER.info("The blocks {}: {}", when, seen);
		check(seen.equals(SEEN), "the player should see the blocks " + when + " as " + SEEN + ", not " + seen);
		String tops = context.computeOnClient(client -> client.theWorld.getHeight(new BlockPos(X, 0, Z)).getY() + " "
				+ client.theWorld.getHeight(new BlockPos(X + 4, 0, Z + 4)).getY());
		check(tops.equals("320 -60"), "the blocks " + when + " and the ground should end at 320 and -60, not " + tops);
	}

	/** Several changes in one section at once, which come in a packet of their own. */
	private static void checkManyChanges(final ClientGameTestContext context, final DedicatedServer server) {
		server.run("fill -9 -50 8 -3 -48 14 stone", "Successfully filled 147 block(s)");
		server.run("fill -9 290 8 -3 292 14 stone", "Successfully filled 147 block(s)");
		server.run("setblock -6 -49 11 glowstone", "Changed the block");
		context.waitFor("the changes", client -> name(client.theWorld, new BlockPos(-6, -49, 11)).equals("glowstone"));
		int seen = context.computeOnClient(client -> {
			int count = 0;
			for (BlockPos pos : BlockPos.getAllInBox(new BlockPos(-12, -53, 5), new BlockPos(0, -45, 17))) {
				count += name(client.theWorld, pos).equals("stone") ? 1 : 0;
				count += name(client.theWorld, pos.up(340)).equals("stone") ? 1 : 0;
			}
			return count;
		});
		check(seen == 293, "the player should see 293 blocks of stone, not " + seen);
	}

	private static void placeBlockEntities(final DedicatedServer server) {
		server.run("setblock 12 -45 12 glowstone", "Changed the block");
		for (int y : new int[] {-50, 5, 290}) {
			server.run("setblock 3 " + y + " 6 skeleton_skull[rotation=4]", "Changed the block");
			server.run("setblock 3 " + y + " 7 red_banner[rotation=8]", "Changed the block");
			server.run("setblock 3 " + y + " 8 oak_sign[rotation=4]{front_text:{messages:[\"at\",\"" + y + "\",\"\",\"\"]}}", "Changed the block");
		}
	}

	private static void checkBlockEntities(final ClientGameTestContext context, final String how) {
		for (int y : new int[] {5, -50, 290}) {
			String seen = context.computeOnClient(client -> describe(client.theWorld, new BlockPos(3, y, 6)) + " "
					+ describe(client.theWorld, new BlockPos(3, y, 7)) + " " + describe(client.theWorld, new BlockPos(3, y, 8)));
			LOGGER.info("The blocks with data that were {} at {}: {}", how, y, seen);
			check(seen.equals("skull 4 banner 1 sign at " + y), "a skull, a banner, and a sign should have been " + how + " at " + y + ", not " + seen);
		}
	}

	private static String describe(final World world, final BlockPos pos) {
		TileEntity data = world.getTileEntity(pos);
		if (data != null && !data.getPos().equals(pos)) {
			return "something of " + data.getPos();
		} else if (data instanceof TileEntitySkull) {
			return "skull " + ((TileEntitySkull) data).getSkullRotation();
		} else if (data instanceof TileEntityBanner) {
			return "banner " + ((TileEntityBanner) data).getBaseColor();
		} else if (data instanceof TileEntitySign) {
			TileEntitySign sign = (TileEntitySign) data;
			return "sign " + sign.signText[0].getUnformattedText() + " " + sign.signText[1].getUnformattedText();
		}
		return name(world, pos);
	}

	/** The light of the sky above the ground, and that of blocks around the glowstone. */
	private static void checkLight(final ClientGameTestContext context) {
		String light = context.computeOnClient(client -> light(client.theWorld, new BlockPos(20, -60, 20)) + ", " + light(client.theWorld, new BlockPos(X, -41, Z))
				+ ", " + light(client.theWorld, new BlockPos(12, -44, 12)) + ", " + light(client.theWorld, new BlockPos(X, 317, Z)));
		LOGGER.info("The light of the sky and of blocks on the ground, under wool, above glowstone, and high above: {}", light);
		check(light.equals("15 0, 14 0, 15 14, 14 13"), "the light should be 15 0, 14 0, 15 14, 14 13, not " + light);
	}

	private static String light(final World world, final BlockPos pos) {
		return world.getLightFor(EnumSkyBlock.SKY, pos) + " " + world.getLightFor(EnumSkyBlock.BLOCK, pos);
	}

	/** The newer server lets the player dig below 0. */
	private static void checkBuilding(final ClientGameTestContext context, final DedicatedServer server) {
		BlockPos ground = new BlockPos(X + 1, -61, Z);
		context.runOnClient(client -> client.playerController.clickBlock(ground, EnumFacing.UP));
		context.waitTicks(SETTLE_TICKS);
		context.runOnClient(client -> check(name(client.theWorld, ground).equals("air"), "the player should have dug the ground"));
		server.run("execute if block " + (X + 1) + " -61 " + Z + " air", "Test passed");
	}

	/** Up there, the player stands on what is above 255. */
	private static void checkAbove(final ClientGameTestContext context, final DedicatedServer server) {
		goTo(context, server, X + 0.5, HIGH);
		context.waitTicks(SETTLE_TICKS);
		context.runOnClient(client -> check(client.thePlayer.posY == HIGH && client.thePlayer.onGround,
				"the player should stand at " + HIGH + ", not at " + client.thePlayer.posY));
	}

	/** What the server takes away and sends again is there again, and nothing of it is anywhere else. */
	private static void checkFarAway(final ClientGameTestContext context, final DedicatedServer server) {
		int near = context.computeOnClient(client -> ViaForgeConnections.farChunks(client.getNetHandler()));
		goTo(context, server, 1000.5, GROUND);
		context.waitTicks(SETTLE_TICKS);
		check(context.computeOnClient(client -> !client.theWorld.getChunkProvider().chunkExists(0, 0)
				|| client.theWorld.getChunkFromChunkCoords(0, 0).isEmpty()), "the server should have taken the first chunks away");
		int far = context.computeOnClient(client -> ViaForgeConnections.farChunks(client.getNetHandler()));
		LOGGER.info("The player had {} chunks with something outside 1.8.9's heights, and has {} far away", near, far);
		check(far > 0 && far <= near, "what was above and below the first chunks should be gone too, but of " + near + " chunks, there are " + far);
		String seen = context.computeOnClient(client -> name(client.theWorld, new BlockPos(1000, -61, Z)) + " " + name(client.theWorld, new BlockPos(1000, 300, Z)));
		check(seen.equals("grass air"), "far away, there should be grass and nothing above, not " + seen);
		goTo(context, server, X + 1.5, GROUND);
		context.waitTicks(SETTLE_TICKS);
		checkBlocks(context, "after coming back");
	}

	/** The Nether has the same heights as in 1.8.9, and the overworld still has its own afterwards. */
	private static void checkOtherWorld(final ClientGameTestContext context, final DedicatedServer server, final String player) {
		server.run("execute in minecraft:the_nether run tp " + player + " 8.5 128.0 8.5", "Teleported " + player);
		context.waitFor("the Nether", client -> client.theWorld.provider.getDimensionId() == -1);
		context.waitTicks(SETTLE_TICKS);
		checkHeights(context, HeightRange.OLD);
		server.run("execute in minecraft:overworld run tp " + player + " " + (X + 1.5) + " " + GROUND + " " + (Z + 0.5), "Teleported " + player);
		context.waitFor("the overworld", client -> client.theWorld.provider.getDimensionId() == 0);
		goTo(context, server, X + 1.5, GROUND);
		context.waitTicks(SETTLE_TICKS);
		checkHeights(context, HeightRange.NEWER);
		checkBlocks(context, "after coming back from the Nether");
	}

	private static void goTo(final ClientGameTestContext context, final DedicatedServer server, final double x, final double y) {
		String player = context.computeOnClient(client -> client.thePlayer.getName());
		server.run("tp " + player + " " + x + " " + y + " " + (Z + 0.5), "Teleported " + player);
		int chunkX = (int) x >> 4;
		context.waitFor("the player at " + x + " " + y, client -> client.thePlayer.posX == x && client.thePlayer.posY <= y
				&& client.thePlayer.posY > y - 3.0 && hasChunks(client, chunkX));
	}

	/** Whether the chunks around the place are there. */
	private static boolean hasChunks(final Minecraft client, final int chunkX) {
		WorldClient world = client.theWorld;
		for (int x = chunkX - 1; x <= chunkX + 1; x++) {
			for (int z = -1; z <= 1; z++) {
				if (!world.getChunkProvider().chunkExists(x, z) || world.getChunkFromChunkCoords(x, z).isEmpty()) {
					return false;
				}
			}
		}
		return true;
	}

	private static String name(final World world, final BlockPos pos) {
		IBlockState state = world.getBlockState(pos);
		int data = state.getBlock().getMetaFromState(state);
		return Block.blockRegistry.getNameForObject(state.getBlock()).getResourcePath() + (data == 0 ? "" : data);
	}
}
