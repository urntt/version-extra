package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.world;
import static com.urntt.versionextra.gametest.VersionExtraBothModsGameTest.NEWER;
import static com.urntt.versionextra.gametest.VersionExtraBothModsGameTest.OLDER;
import static com.urntt.versionextra.gametest.VersionExtraBothModsGameTest.choose;

import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.block.BlockSlab;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fml.common.Loader;

/** Checks that what urntt/version-forge adds also works at the new heights, if that mod is there too. */
final class VersionExtraBothModsHeightGameTest implements ClientGameTest {
	private static final String PACKAGE = "com.urntt.version.";
	private static final String[] RULES = {"EXECUTE_COMMAND", "WATERLOGGING"};
	private static final String SKY = "SKY_BELOW";
	private static final int X = 9;
	private static final int Z = 9;
	/** Two of them would be at the same place if a chunk only counted 256 heights. */
	private static final int[] WET = {-64, -40, 4, 192, 300, 319};
	private static final int DRY = 216;

	@Override
	public void run(final ClientGameTestContext context) {
		if (!Loader.isModLoaded("version")) {
			LOGGER.info("urntt/version-forge is not here, so there is nothing to check with it");
			return;
		}
		context.createWorld();
		TestWorld.moveToOrigin(context);
		for (String rule : RULES) {
			choose(context, rule, NEWER);
		}
		TestWorld.waitForAnswer(context, 2);
		checkCommands(context);
		checkSurfaces(context);
		checkWater(context);
		checkChunkBorders(context);
		checkSky(context);
		for (String rule : RULES) {
			choose(context, rule, OLDER);
		}
		context.leaveWorld();
	}

	/** The commands of the other mod find blocks at all heights and refuse those outside of the world. */
	private static void checkCommands(final ClientGameTestContext context) {
		context.runCommand("setblock " + X + " -64 " + Z + " stone");
		context.runCommand("setblock " + X + " 319 " + Z + " stone");
		String found = context.computeOnServer(server -> executes(server, "execute if block " + X + " -64 " + Z + " stone") + " "
				+ executes(server, "execute if block " + X + " 319 " + Z + " stone") + " " + executes(server, "execute if block " + X + " 318 " + Z + " stone") + " "
				+ executes(server, "execute if block " + X + " -65 " + Z + " air") + " " + executes(server, "execute if block " + X + " 320 " + Z + " air"));
		LOGGER.info("What /execute finds at -64, 319, 318, -65, and 320: {}", found);
		check(found.equals("1 1 0 0 0"), "/execute should find blocks from -64 to 319, not " + found);
	}

	private static int executes(final MinecraftServer server, final String command) {
		return Math.min(server.getCommandManager().executeCommand(server, command), 1);
	}

	/** The highest block of a column is below 0, or there is none. */
	private static void checkSurfaces(final ClientGameTestContext context) {
		String surfaces = surface(context, -30) + " " + surface(context, 310) + " " + surface(context, null);
		LOGGER.info("The heights above the highest blocks: {}", surfaces);
		check(surfaces.equals("-29 311 -64"), "/execute positioned over should go to -29, 311, and -64, not to " + surfaces);
	}

	/** Where a block that is placed on the ground of a column goes, whose highest block is at {@code highest}. */
	private static int surface(final ClientGameTestContext context, final Integer highest) {
		context.runOnServer(server -> {
			for (int y = -64; y < 320; y++) {
				world(server).setBlockToAir(new BlockPos(X, y, Z));
			}
			if (highest != null) {
				world(server).setBlockState(new BlockPos(X, highest, Z), Blocks.stone.getDefaultState());
			}
		});
		context.runCommand("execute positioned " + X + " 100 " + Z + " positioned over world_surface run setblock ~ ~ ~ glass");
		return context.computeOnServer(server -> {
			for (int y = -64; y < 320; y++) {
				if (world(server).getBlockState(new BlockPos(X, y, Z)).getBlock() == Blocks.glass) {
					return y;
				}
			}
			return Integer.MIN_VALUE;
		});
	}

	/** Water in blocks is known at its height on both sides, also after the world was saved and loaded. */
	private static void checkWater(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			for (int y : WET) {
				BlockPos pos = new BlockPos(-X, y, -Z);
				world(server).setBlockState(pos, Blocks.stone_slab.getDefaultState().withProperty(BlockSlab.HALF, BlockSlab.EnumBlockHalf.BOTTOM));
				water(world(server), "add", pos);
			}
			world(server).setBlockState(new BlockPos(-X, DRY, -Z), Blocks.stone_slab.getDefaultState());
		});
		TestWorld.waitForAnswer(context, 2);
		checkWet(context, "placed");
		context.leaveWorld();
		context.reopenWorld();
		context.waitFor("the chunk", client -> client.theWorld.isBlockLoaded(new BlockPos(-X, 0, -Z))
				&& client.theWorld.getBlockState(new BlockPos(-X, DRY, -Z)).getBlock() == Blocks.stone_slab);
		TestWorld.waitForAnswer(context, 2);
		checkWet(context, "loaded");
	}

	private static void checkWet(final ClientGameTestContext context, final String when) {
		String server = context.computeOnServer(running -> wet(world(running)));
		String client = context.computeOnClient(game -> wet(game.theWorld));
		LOGGER.info("The wet blocks that were {}: {}on the server, {}on the client", when, server, client);
		StringBuilder expected = new StringBuilder();
		for (int y : WET) {
			expected.append(y).append(' ');
		}
		check(server.equals(expected.toString()), "the server should have " + expected + "with water that was " + when + ", not " + server);
		check(client.equals(expected.toString()), "the client should have " + expected + "with water that was " + when + ", not " + client);
	}

	private static String wet(final World world) {
		StringBuilder places = new StringBuilder();
		Method isNoted = Internals.method(other("water.Waterlogging"), "isNoted", Chunk.class, BlockPos.class);
		for (int y = -64; y < 320; y++) {
			BlockPos pos = new BlockPos(-X, y, -Z);
			if ((Boolean) Internals.call(isNoted, null, world.getChunkFromBlockCoords(pos), pos)) {
				places.append(y).append(' ');
			}
		}
		return places.toString();
	}

	private static void water(final World world, final String action, final BlockPos pos) {
		Internals.call(Internals.method(other("water.Waterlogging"), action, World.class, BlockPos.class), null, world, pos);
	}

	/**
	 * The newer sky ends higher above the horizon for those below the world, which starts at -64 here. Elsewhere, and in 1.8.9,
	 * a part of it is still seen there through the fog.
	 */
	private static void checkSky(final ClientGameTestContext context) {
		// The crosshair would be in the middle.
		context.runOnClient(client -> client.gameSettings.hideGUI = true);
		choose(context, SKY, NEWER);
		check(isFogAboveHorizon(context, -70), "below the world, the fog should cover what is 9 degrees above the horizon");
		check(!isFogAboveHorizon(context, -20), "in the world, the fog should not cover what is 9 degrees above the horizon");
		choose(context, SKY, OLDER);
		check(!isFogAboveHorizon(context, -70), "1.8.9's sky should not be covered above the horizon");
		context.runOnClient(client -> client.gameSettings.hideGUI = false);
	}

	private static boolean isFogAboveHorizon(final ClientGameTestContext context, final int height) {
		context.runCommand("tp @a 200.5 " + height + " 200.5 0 -9");
		context.waitFor("the player at " + height, client -> Math.abs(client.thePlayer.posY - height) < 0.1 && client.thePlayer.posX > 200.0);
		TestWorld.waitForAnswer(context, 10);
		context.waitForFrames(5);
		int seen = VersionExtraHeightLooksGameTest.colorInMiddle(context.takeScreenshot("version-extra-both-mods-sky" + height));
		int fog = context.computeOnClient(VersionExtraHeightLooksGameTest::fogColor);
		LOGGER.info("Looking up by 9 degrees at {}, one sees the color {}, with fog of the color {}", height, Integer.toHexString(seen), Integer.toHexString(fog));
		return VersionExtraHeightLooksGameTest.isClose(seen, fog);
	}

	/** The lines around chunks go from the bottom of the world to its top. */
	private static void checkChunkBorders(final ClientGameTestContext context) {
		String borders = context.computeOnClient(client -> {
			Method draw = Internals.method(other("client.debug.ChunkBorders"), "draw", Entity.class, float.class);
			List<DrawnVertices.Batch> batches = DrawnVertices.batches(() -> Internals.call(draw, null, client.thePlayer, 0.0F));
			StringBuilder text = new StringBuilder();
			for (DrawnVertices.Batch batch : batches) {
				double lowest = batch.vertices.stream().mapToDouble(vertex -> vertex.y).min().orElse(0.0);
				double highest = batch.vertices.stream().mapToDouble(vertex -> vertex.y).max().orElse(0.0);
				text.append(batch.vertices.size() / 2).append(" lines from ").append((int) lowest).append(" to ").append((int) highest).append("; ");
			}
			return text.toString();
		});
		LOGGER.info("The chunk borders: {}", borders);
		// 20 thick pillars and a ring of four lines for each section, 28 thin ones and a ring every two blocks, and one section.
		check(borders.equals("120 lines from -64 to 320; 800 lines from -64 to 320; 12 lines from 0 to 16; "),
				"the chunk borders should reach from -64 to 320, not be " + borders);
	}

	private static Class<?> other(final String name) {
		try {
			return Class.forName(PACKAGE + name);
		} catch (ClassNotFoundException e) {
			throw new AssertionError(e);
		}
	}
}
