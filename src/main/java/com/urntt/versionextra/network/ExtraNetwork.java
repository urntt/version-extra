package com.urntt.versionextra.network;

import com.urntt.versionextra.VersionExtraMod;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/** The mod's messages. Everyone on a server with the mod has it, so everyone understands them. */
public final class ExtraNetwork {
	private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(VersionExtraMod.MOD_ID);

	private ExtraNetwork() {
	}

	public static void register() {
		int number = 0;
		CHANNEL.registerMessage(CooldownMessage.Handler.class, CooldownMessage.class, number++, Side.CLIENT);
		CHANNEL.registerMessage(BrokenItemMessage.Handler.class, BrokenItemMessage.class, number++, Side.CLIENT);
		CHANNEL.registerMessage(TotemMessage.Handler.class, TotemMessage.class, number++, Side.CLIENT);
		CHANNEL.registerMessage(WindMessage.Handler.class, WindMessage.class, number++, Side.CLIENT);
		CHANNEL.registerMessage(SmashMessage.Handler.class, SmashMessage.class, number++, Side.CLIENT);
		CHANNEL.registerMessage(StartGlideMessage.Handler.class, StartGlideMessage.class, number++, Side.SERVER);
		CHANNEL.registerMessage(ChooseInBundleMessage.Handler.class, ChooseInBundleMessage.class, number++, Side.SERVER);
		CHANNEL.registerMessage(SpearHitMessage.Handler.class, SpearHitMessage.class, number++, Side.CLIENT);
		CHANNEL.registerMessage(StabMessage.Handler.class, StabMessage.class, number++, Side.SERVER);
	}

	public static void send(final EntityPlayerMP player, final IMessage message) {
		if (player.playerNetServerHandler != null) {
			CHANNEL.sendTo(message, player);
		}
	}

	/** Sends {@code message} to everyone who sees {@code entity}, which includes itself. */
	public static void sendToViewers(final Entity entity, final IMessage message) {
		if (entity instanceof EntityPlayerMP) {
			send((EntityPlayerMP) entity, message);
		}
		((WorldServer) entity.worldObj).getEntityTracker().getTrackingPlayers(entity)
				.forEach(viewer -> send((EntityPlayerMP) viewer, message));
	}

	public static void sendToServer(final IMessage message) {
		CHANNEL.sendToServer(message);
	}
}
