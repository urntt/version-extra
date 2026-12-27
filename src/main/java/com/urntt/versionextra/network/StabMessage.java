package com.urntt.versionextra.network;

import com.urntt.versionextra.spear.Stab;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Tells the server that its player stabs with a spear. */
public final class StabMessage implements IMessage {
	@Override
	public void toBytes(final ByteBuf buffer) {
	}

	@Override
	public void fromBytes(final ByteBuf buffer) {
	}

	/** Called by Forge on a network thread. */
	public static final class Handler implements IMessageHandler<StabMessage, IMessage> {
		@Override
		public IMessage onMessage(final StabMessage message, final MessageContext context) {
			EntityPlayerMP player = context.getServerHandler().playerEntity;
			player.getServerForPlayer().addScheduledTask(() -> {
				player.markPlayerActive();
				Stab.attack(player);
			});
			return null;
		}
	}
}
