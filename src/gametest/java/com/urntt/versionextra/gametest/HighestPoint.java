package com.urntt.versionextra.gametest;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Remembers how high a player gets on the server, whose ticks may each have several movements of the client, or none. */
public final class HighestPoint {
	private volatile double y = Double.NEGATIVE_INFINITY;

	private HighestPoint() {
	}

	static HighestPoint start() {
		HighestPoint point = new HighestPoint();
		MinecraftForge.EVENT_BUS.register(point);
		return point;
	}

	/** Forgets what was until now. */
	void reset() {
		this.y = Double.NEGATIVE_INFINITY;
	}

	double end() {
		MinecraftForge.EVENT_BUS.unregister(this);
		return this.y;
	}

	/** The server moves the player by itself during the tick, but what the client said counts until then and again after it. */
	@SubscribeEvent
	public void onPlayerTick(final TickEvent.PlayerTickEvent event) {
		if (event.phase == TickEvent.Phase.START && !event.player.worldObj.isRemote) {
			this.y = Math.max(this.y, event.player.posY);
		}
	}
}
