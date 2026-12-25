package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;

import com.google.common.collect.ImmutableMap;
import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.height.HeightRange;
import com.urntt.versionextra.height.Heights;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.network.internal.FMLNetworkHandler;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Joins real dedicated servers. A server with the mod only lets clients with the same version of it in, and a client
 * with the mod can still join a server without it. Only the worlds of the former have more heights.
 */
final class VersionExtraServerGameTest implements ClientGameTest {
	private static final BlockPos PLACE = new BlockPos(5, 0, 5);
	/** Around where the old world ends and the new one does. */
	private static final int[] HEIGHTS = {0, -1, -40, -64, 255, 256, 300, 319};
	private static final String[] BLOCKS = {"stone", "stone", "wool 14", "glowstone", "stone", "stone", "wool 5", "glowstone"};
	private static final String PLACED = "Block placed";
	/** What a server with and one without the mod say to placing them. */
	private static final String[] NEWER_REPLIES = {PLACED, PLACED, PLACED, PLACED, PLACED, PLACED, PLACED, PLACED};
	private static final String[] OLD_REPLIES = {PLACED, "is too small", "is too small", "is too small", PLACED,
			"Cannot place block outside of the world", "is too big", "is too big"};

	@Override
	public void run(final ClientGameTestContext context) {
		checkRemoteMods();
		File directory = context.computeOnClient(client -> client.mcDataDir);
		try (DedicatedServer server = DedicatedServer.start(directory, "server-with-mod", true)) {
			VanillaLogin vanilla = logIn(server);
			check(!vanilla.accepted && vanilla.reason.contains("requires FML/Forge"),
					"a server with the mod should refuse a client without it");
			build(context, server, NEWER_REPLIES);
			checkHeights(context, server, HeightRange.NEWER, "0:stone -1:stone -40:wool14 -64:glowstone 255:stone 256:stone 300:wool5 319:glowstone ");
			checkChanges(context, server);
			context.leaveServer();
			server.checkNoErrors();
		}
		try (DedicatedServer server = DedicatedServer.start(directory, "server-without-mod", false)) {
			check(logIn(server).accepted, "a server without the mod should let every client in");
			build(context, server, OLD_REPLIES);
			checkHeights(context, server, HeightRange.OLD, "0:stone -1:air -40:air -64:air 255:stone 256:air 300:air 319:air ");
			context.leaveServer();
			server.checkNoErrors();
		}
	}

	/** Places blocks at several heights, to which the server says {@code replies}, and joins it anew to get them all at once. */
	private static void build(final ClientGameTestContext context, final DedicatedServer server, final String[] replies) {
		context.joinServer(server.address());
		goTo(context, server, TestWorld.GROUND);
		for (int i = 0; i < HEIGHTS.length; i++) {
			server.run("setblock " + PLACE.getX() + " " + HEIGHTS[i] + " " + PLACE.getZ() + " " + BLOCKS[i], replies[i]);
		}
		context.leaveServer();
		context.joinServer(server.address());
	}

	/** Checks how high the client thinks the world is, and what the chunk that it was sent holds. */
	private static void checkHeights(final ClientGameTestContext context, final DedicatedServer server, final HeightRange range, final String blocks) {
		goTo(context, server, 6.0);
		String[] seen = context.computeOnClient(client -> {
			StringBuilder text = new StringBuilder();
			for (int y : HEIGHTS) {
				text.append(y).append(':').append(name(client, PLACE.up(y))).append(' ');
			}
			return new String[] {Heights.bottom(client.theWorld) + " to " + (Heights.top(client.theWorld) - 1), text.toString()};
		});
		LOGGER.info("On the server, the world goes from {} with {}", seen[0], seen[1]);
		check(seen[0].equals(range.toString()), "the heights should be " + range + ", not " + seen[0]);
		check(seen[1].equals(blocks), "the player should see " + blocks + ", not " + seen[1]);
	}

	/** Changes blocks, one by one and many at once, while the player sees them. */
	private static void checkChanges(final ClientGameTestContext context, final DedicatedServer server) {
		server.run("setblock 3 -30 3 gold_block", PLACED);
		server.run("setblock 3 310 3 iron_block", PLACED);
		server.run("fill 8 -60 8 14 -58 14 stone", "147 blocks filled");
		server.run("fill 8 300 8 14 302 14 stone", "147 blocks filled");
		server.run("setblock 11 -59 11 glowstone", PLACED);
		context.waitFor("the changes", client -> name(client, new BlockPos(11, -59, 11)).equals("glowstone"));
		String seen = context.computeOnClient(client -> {
			int count = 0;
			for (BlockPos pos : BlockPos.getAllInBox(new BlockPos(8, -60, 8), new BlockPos(14, -58, 14))) {
				count += client.theWorld.getBlockState(pos).getBlock() == Blocks.stone ? 1 : 0;
				count += client.theWorld.getBlockState(pos.up(360)).getBlock() == Blocks.stone ? 1 : 0;
			}
			return name(client, new BlockPos(3, -30, 3)) + " " + name(client, new BlockPos(3, 310, 3)) + " " + count;
		});
		check(seen.equals("gold_block iron_block 293"), "the player should see all changes, not " + seen);
		// Down there, the player stands on what the server also knows of.
		goTo(context, server, -57.0);
		context.waitTicks(40);
		context.runOnClient(client -> check(client.thePlayer.posY == -57.0 && client.thePlayer.onGround, "the player should stand below 0, not at "
				+ client.thePlayer.posY));
		goTo(context, server, 6.0);
	}

	private static void goTo(final ClientGameTestContext context, final DedicatedServer server, final double y) {
		String player = context.computeOnClient(client -> client.thePlayer.getName());
		server.run("tp " + player + " 11.5 " + y + " 11.5", "Teleported " + player);
		context.waitFor("the player at " + y, client -> client.thePlayer.posX == 11.5 && client.thePlayer.posY <= y && client.thePlayer.posY > y - 3.0
				&& client.theWorld.getChunkProvider().chunkExists(0, 0) && !client.theWorld.getChunkFromChunkCoords(0, 0).isEmpty());
	}

	private static String name(final Minecraft client, final BlockPos pos) {
		IBlockState state = client.theWorld.getBlockState(pos);
		int data = state.getBlock().getMetaFromState(state);
		return Block.blockRegistry.getNameForObject(state.getBlock()).getResourcePath() + (data == 0 ? "" : data);
	}

	/** What Forge answers to the mods the other side has. */
	private static void checkRemoteMods() {
		String version = Loader.instance().getIndexedModList().get(VersionExtraMod.MOD_ID).getVersion();
		check(accepts(ImmutableMap.of(VersionExtraMod.MOD_ID, version), Side.CLIENT), "clients with the same version should be accepted");
		check(!accepts(ImmutableMap.of(VersionExtraMod.MOD_ID, version + "x"), Side.CLIENT), "clients with another version should be refused");
		check(!accepts(ImmutableMap.<String, String>of(), Side.CLIENT), "clients without the mod should be refused");
		check(accepts(ImmutableMap.<String, String>of(), Side.SERVER), "servers without the mod should be accepted");
	}

	private static boolean accepts(final Map<String, String> remoteMods, final Side side) {
		String rejection = FMLNetworkHandler.checkModList(remoteMods, side);
		LOGGER.info("Forge's answer to a {} with the mods {}: {}", side, remoteMods, rejection);
		return rejection == null;
	}

	private static VanillaLogin logIn(final DedicatedServer server) {
		try {
			VanillaLogin login = VanillaLogin.attempt(server.port());
			LOGGER.info("A client without Forge was {} {}", login.accepted ? "accepted" : "refused:", login.reason);
			return login;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
