package com.urntt.versionextra.network;

import com.urntt.versionextra.VersionExtraMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.item.Item;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Tells a client that its player cannot use a kind of item for some time. */
public final class CooldownMessage implements IMessage {
	/** The longest number that a message holds, in bytes. */
	private static final int LONGEST = 5;

	private int item;
	private int ticks;

	/** For Forge, which then calls {@link #fromBytes}. */
	public CooldownMessage() {
	}

	public CooldownMessage(final Item item, final int ticks) {
		this.item = Item.getIdFromItem(item);
		this.ticks = ticks;
	}

	@Override
	public void toBytes(final ByteBuf buffer) {
		ByteBufUtils.writeVarInt(buffer, this.item, LONGEST);
		ByteBufUtils.writeVarInt(buffer, this.ticks, LONGEST);
	}

	@Override
	public void fromBytes(final ByteBuf buffer) {
		this.item = ByteBufUtils.readVarInt(buffer, LONGEST);
		this.ticks = ByteBufUtils.readVarInt(buffer, LONGEST);
	}

	/** Called by Forge on a network thread. */
	public static final class Handler implements IMessageHandler<CooldownMessage, IMessage> {
		@Override
		public IMessage onMessage(final CooldownMessage message, final MessageContext context) {
			VersionExtraMod.proxy.startCooldown(Item.getItemById(message.item), message.ticks);
			return null;
		}
	}
}
