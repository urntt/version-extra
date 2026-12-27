package com.urntt.versionextra.client.item;

import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** How long ago the last tick is in the frame that is drawn, for what the game does not tell. */
public final class FrameTime {
	private static float partialTicks;

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onFrame(final TickEvent.RenderTickEvent event) {
		partialTicks = event.renderTickTime;
	}

	/** Part of a tick, from 0 to 1. */
	public static float partialTicks() {
		return partialTicks;
	}
}
