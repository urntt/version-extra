package com.urntt.versionextra.gametest;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.WorldServer;

/** What the tests share to reach the world and its player on the server, and to wait for it. */
final class TestWorld {
	/** The height of the ground in a superflat world. */
	static final double GROUND = 4.0;
	/** How many blocks around the origin have to be loaded; entities only move with 32 around them. */
	private static final int LOADED_REACH = 80;
	private static final int CHUNK_TICKS = 400;
	private static final int CLIENT_TICKS = 2;
	private static final int PACE_TICKS = 10;
	private static final int PACE_ROUNDS = 40;

	private TestWorld() {
	}

	/**
	 * Moves the player and the world's spawn point to the origin, so that a test's places lie in loaded chunks: a superflat
	 * world may put them hundreds of blocks away.
	 */
	static void moveToOrigin(final ClientGameTestContext context) {
		// Vanilla lets nothing hurt a player who has just joined.
		context.runOnServer(server -> Internals.set(player(server), EntityPlayerMP.class, "respawnInvulnerabilityTicks", 0));
		context.runCommand("setworldspawn 0 4 0");
		context.runCommand("tp @a 0.5 4 0.5 0 0");
		for (int ticks = 0; !context.computeOnServer(TestWorld::hasLoadedOrigin); ticks++) {
			ClientGameTestContext.check(ticks < CHUNK_TICKS, "the chunks around the origin should load");
			context.waitTick();
		}
		context.waitFor("the player at the origin", client -> client.thePlayer.onGround && Math.abs(client.thePlayer.posX) < 1.0);
		waitForPace(context);
	}

	/** Waits until the server has made up for the time that something, like creating the world, took. */
	static void waitForPace(final ClientGameTestContext context) {
		for (int round = 0;; round++) {
			int before = context.computeOnServer(server -> server.getTickCounter());
			context.waitTicks(PACE_TICKS);
			int ticks = context.computeOnServer(server -> server.getTickCounter()) - before;
			if (Math.abs(ticks - PACE_TICKS) <= 2) {
				return;
			}
			ClientGameTestContext.check(round < PACE_ROUNDS, "the server should be as fast as the client, not have " + ticks + " ticks in " + PACE_TICKS);
		}
	}

	private static boolean hasLoadedOrigin(final MinecraftServer server) {
		return world(server).isAreaLoaded(BlockPos.ORIGIN, LOADED_REACH);
	}

	/** Lets both sides run {@code ticks} ticks at least. Neither is a clock for the other: whoever was held up hurries afterwards. */
	static void waitForServer(final ClientGameTestContext context, final int ticks) {
		int end = context.computeOnServer(server -> server.getTickCounter()) + ticks;
		context.waitTicks(ticks);
		context.waitFor("the server's tick " + end, client -> client.getIntegratedServer().getTickCounter() >= end || client.isGamePaused());
	}

	/** Waits until the client knows what the server did in its next {@code ticks} ticks. */
	static void waitForAnswer(final ClientGameTestContext context, final int ticks) {
		waitForServer(context, ticks);
		context.waitTicks(CLIENT_TICKS);
	}

	static WorldServer world(final MinecraftServer server) {
		return server.worldServerForDimension(0);
	}

	static EntityPlayerMP player(final MinecraftServer server) {
		return server.getConfigurationManager().getPlayerList().get(0);
	}
}
