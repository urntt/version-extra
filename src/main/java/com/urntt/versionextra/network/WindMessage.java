package com.urntt.versionextra.network;

import com.urntt.versionextra.VersionExtraMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.util.Vec3;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Tells a client where wind burst, or how it pushes the player. */
public final class WindMessage implements IMessage {
	private Kind kind;
	/** The place of the burst, or the push. */
	private Vec3 value;

	/** For Forge, which then calls {@link #fromBytes}. */
	public WindMessage() {
	}

	private WindMessage(final Kind kind, final Vec3 value) {
		this.kind = kind;
		this.value = value;
	}

	public static WindMessage gusts(final Vec3 center, final boolean isLarge) {
		return new WindMessage(isLarge ? Kind.LARGE : Kind.SMALL, center);
	}

	public static WindMessage push(final Vec3 push) {
		return new WindMessage(Kind.PUSH, push);
	}

	@Override
	public void toBytes(final ByteBuf buffer) {
		buffer.writeByte(this.kind.ordinal());
		buffer.writeDouble(this.value.xCoord);
		buffer.writeDouble(this.value.yCoord);
		buffer.writeDouble(this.value.zCoord);
	}

	@Override
	public void fromBytes(final ByteBuf buffer) {
		this.kind = Kind.values()[Math.min(buffer.readUnsignedByte(), Kind.values().length - 1)];
		this.value = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
	}

	private enum Kind {
		SMALL, LARGE, PUSH
	}

	/** Called by Forge on a network thread. */
	public static final class Handler implements IMessageHandler<WindMessage, IMessage> {
		@Override
		public IMessage onMessage(final WindMessage message, final MessageContext context) {
			if (message.kind == Kind.PUSH) {
				VersionExtraMod.proxy.pushPlayer(message.value);
			} else {
				VersionExtraMod.proxy.showGusts(message.value, message.kind == Kind.LARGE);
			}
			return null;
		}
	}
}
