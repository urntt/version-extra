package com.urntt.versionextra.network;

import com.urntt.versionextra.VersionExtraMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Tells a client that something in the hand of an entity broke. 1.8.9 does not tell the one who holds it. */
public final class BrokenItemMessage implements IMessage {
	private int entity;
	private ItemStack stack;

	/** For Forge, which then calls {@link #fromBytes}. */
	public BrokenItemMessage() {
	}

	public BrokenItemMessage(final Entity entity, final ItemStack stack) {
		this.entity = entity.getEntityId();
		this.stack = new ItemStack(stack.getItem());
	}

	@Override
	public void toBytes(final ByteBuf buffer) {
		buffer.writeInt(this.entity);
		ByteBufUtils.writeItemStack(buffer, this.stack);
	}

	@Override
	public void fromBytes(final ByteBuf buffer) {
		this.entity = buffer.readInt();
		this.stack = ByteBufUtils.readItemStack(buffer);
	}

	/** Called by Forge on a network thread. */
	public static final class Handler implements IMessageHandler<BrokenItemMessage, IMessage> {
		@Override
		public IMessage onMessage(final BrokenItemMessage message, final MessageContext context) {
			VersionExtraMod.proxy.showBrokenItem(message.entity, message.stack);
			return null;
		}
	}
}
