package com.urntt.versionextra.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Writes down something on the server at the end of every tick. */
public final class TickLog {
	private final MinecraftServer server;
	private final Function<MinecraftServer, String> what;
	private final int ticks;
	private final List<String> lines = new ArrayList<>();

	private TickLog(final MinecraftServer server, final Function<MinecraftServer, String> what, final int ticks) {
		this.server = server;
		this.what = what;
		this.ticks = ticks;
	}

	/** Does {@code start} at the beginning of a tick, and returns {@code what} is there after this tick and the ones behind it. */
	static List<String> of(final ClientGameTestContext context, final int ticks, final Consumer<MinecraftServer> start,
			final Function<MinecraftServer, String> what) {
		TickLog log = context.computeOnServer(server -> {
			start.accept(server);
			TickLog created = new TickLog(server, what, ticks);
			MinecraftForge.EVENT_BUS.register(created);
			return created;
		});
		TestWorld.waitForServer(context, ticks + 1);
		context.runOnServer(server -> MinecraftForge.EVENT_BUS.unregister(log));
		ClientGameTestContext.check(log.lines.size() == ticks, "all " + ticks + " ticks should be written down, not " + log.lines);
		return log.lines;
	}

	@SubscribeEvent
	public void onTick(final TickEvent.ServerTickEvent event) {
		if (event.phase == TickEvent.Phase.END && this.lines.size() < this.ticks) {
			this.lines.add(this.what.apply(this.server));
		}
	}
}
