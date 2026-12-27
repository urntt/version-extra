package com.urntt.versionextra.network;

import com.urntt.versionextra.VersionExtraMod;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Tells a client that the spear someone holds out hit something. */
public final class SpearHitMessage implements IMessage {
	private int entityId;

	/** For Forge, which then calls {@link #fromBytes}. */
	public SpearHitMessage() {
	}

	public SpearHitMessage(final int entityId) {
		this.entityId = entityId;
	}

	@Override
	public void toBytes(final ByteBuf buffer) {
		buffer.writeInt(this.entityId);
	}

	@Override
	public void fromBytes(final ByteBuf buffer) {
		this.entityId = buffer.readInt();
	}

	/** Called by Forge on a network thread. */
	public static final class Handler implements IMessageHandler<SpearHitMessage, IMessage> {
		@Override
		public IMessage onMessage(final SpearHitMessage message, final MessageContext context) {
			VersionExtraMod.proxy.showSpearHit(message.entityId);
			return null;
		}
	}
}
