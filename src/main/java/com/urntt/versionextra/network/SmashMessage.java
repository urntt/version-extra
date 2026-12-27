package com.urntt.versionextra.network;

import com.urntt.versionextra.VersionExtraMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.util.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Tells a client from which block a mace raised dust. */
public final class SmashMessage implements IMessage {
	private BlockPos ground;

	/** For Forge, which then calls {@link #fromBytes}. */
	public SmashMessage() {
	}

	public SmashMessage(final BlockPos ground) {
		this.ground = ground;
	}

	@Override
	public void toBytes(final ByteBuf buffer) {
		buffer.writeInt(this.ground.getX());
		buffer.writeInt(this.ground.getY());
		buffer.writeInt(this.ground.getZ());
	}

	@Override
	public void fromBytes(final ByteBuf buffer) {
		this.ground = new BlockPos(buffer.readInt(), buffer.readInt(), buffer.readInt());
	}

	/** Called by Forge on a network thread. */
	public static final class Handler implements IMessageHandler<SmashMessage, IMessage> {
		@Override
		public IMessage onMessage(final SmashMessage message, final MessageContext context) {
			VersionExtraMod.proxy.showSmash(message.ground);
			return null;
		}
	}
}
