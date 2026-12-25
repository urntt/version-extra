package com.urntt.versionextra.client.height;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.height.HeightRange;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;

/** Knows how far down and up the worlds of the server go that the player is on. */
public final class ServerHeights {
	private static final String REGISTER = "REGISTER";

	private static volatile boolean hasMod;
	/** What a newer server said of the world that the player is in, or {@code null} on servers of 1.8.9. */
	private static volatile HeightRange newer;

	/** The first thing that Forge's servers tell is which channels their mods have. That comes before any world. */
	@SubscribeEvent
	public void learnChannels(final FMLNetworkEvent.CustomPacketRegistrationEvent<?> event) {
		if (event.side == Side.CLIENT && event.operation.equals(REGISTER) && event.registrations.contains(VersionExtraMod.MOD_ID)) {
			hasMod = true;
		}
	}

	/** Called on a network thread, before the client hears of the world. */
	public static void setNewer(final HeightRange heights) {
		newer = heights;
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void disconnect(final FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
		hasMod = false;
		newer = null;
	}

	/** The heights of a world on the server, which is the overworld or another one. */
	public static HeightRange of(final boolean isOverworld) {
		HeightRange translated = newer;
		if (translated != null) {
			return translated;
		}
		return hasMod && isOverworld ? HeightRange.NEWER : HeightRange.OLD;
	}
}
