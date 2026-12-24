package com.urntt.versionextra.network;

import com.urntt.versionextra.glide.Gliding;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Tells the server that its player spread their wings. */
public final class StartGlideMessage implements IMessage {
	@Override
	public void toBytes(final ByteBuf buffer) {
	}

	@Override
	public void fromBytes(final ByteBuf buffer) {
	}

	/** Called by Forge on a network thread. */
	public static final class Handler implements IMessageHandler<StartGlideMessage, IMessage> {
		@Override
		public IMessage onMessage(final StartGlideMessage message, final MessageContext context) {
			EntityPlayerMP player = context.getServerHandler().playerEntity;
			player.getServerForPlayer().addScheduledTask(() -> {
				player.markPlayerActive();
				if (!Gliding.start(player)) {
					Gliding.refuse(player);
				}
			});
			return null;
		}
	}
}
