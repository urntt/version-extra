package com.urntt.versionextra.network;

import com.urntt.versionextra.VersionExtraMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Tells a client that a totem of undying saved an entity. */
public final class TotemMessage implements IMessage {
	private int entity;

	/** For Forge, which then calls {@link #fromBytes}. */
	public TotemMessage() {
	}

	public TotemMessage(final Entity entity) {
		this.entity = entity.getEntityId();
	}

	@Override
	public void toBytes(final ByteBuf buffer) {
		buffer.writeInt(this.entity);
	}

	@Override
	public void fromBytes(final ByteBuf buffer) {
		this.entity = buffer.readInt();
	}

	/** Called by Forge on a network thread. */
	public static final class Handler implements IMessageHandler<TotemMessage, IMessage> {
		@Override
		public IMessage onMessage(final TotemMessage message, final MessageContext context) {
			VersionExtraMod.proxy.showTotem(message.entity);
			return null;
		}
	}
}
