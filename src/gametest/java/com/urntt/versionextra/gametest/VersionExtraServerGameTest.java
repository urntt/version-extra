package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;

import com.google.common.collect.ImmutableMap;
import com.urntt.versionextra.VersionExtraMod;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.network.internal.FMLNetworkHandler;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Joins real dedicated servers. A server with the mod only lets clients with the same version of it in, and a client
 * with the mod can still join a server without it.
 */
final class VersionExtraServerGameTest implements ClientGameTest {
	@Override
	public void run(final ClientGameTestContext context) {
		checkRemoteMods();
		File directory = context.computeOnClient(client -> client.mcDataDir);
		try (DedicatedServer server = DedicatedServer.start(directory, "server-with-mod", true)) {
			VanillaLogin vanilla = logIn(server);
			check(!vanilla.accepted && vanilla.reason.contains("requires FML/Forge"),
					"a server with the mod should refuse a client without it");
			context.joinServer(server.address());
			context.leaveServer();
			server.checkNoErrors();
		}
		try (DedicatedServer server = DedicatedServer.start(directory, "server-without-mod", false)) {
			check(logIn(server).accepted, "a server without the mod should let every client in");
			context.joinServer(server.address());
			context.leaveServer();
			server.checkNoErrors();
		}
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
