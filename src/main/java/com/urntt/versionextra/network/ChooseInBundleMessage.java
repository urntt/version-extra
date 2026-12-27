package com.urntt.versionextra.network;

import com.urntt.versionextra.bundle.BundleChoice;
import com.urntt.versionextra.bundle.ItemBundle;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Tells the server which stack in a bundle its player chose ({@code ServerboundSelectBundleItemPacket}). */
public final class ChooseInBundleMessage implements IMessage {
	private int slot;
	private int index;

	/** Used by Forge. */
	public ChooseInBundleMessage() {
	}

	/** The {@code slot} of the window that the bundle is in, and the place of the stack in the bundle. */
	public ChooseInBundleMessage(final int slot, final int index) {
		this.slot = slot;
		this.index = index;
	}

	@Override
	public void toBytes(final ByteBuf buffer) {
		buffer.writeInt(this.slot);
		buffer.writeInt(this.index);
	}

	@Override
	public void fromBytes(final ByteBuf buffer) {
		this.slot = buffer.readInt();
		this.index = buffer.readInt();
	}

	private void apply(final EntityPlayerMP player) {
		Container window = player.openContainer;
		if (this.slot < 0 || this.slot >= window.inventorySlots.size()) {
			return;
		}
		ItemStack stack = window.getSlot(this.slot).getStack();
		if (ItemBundle.isBundle(stack)) {
			BundleChoice.set(player, stack, this.index);
		}
	}

	/** Called by Forge on a network thread. */
	public static final class Handler implements IMessageHandler<ChooseInBundleMessage, IMessage> {
		@Override
		public IMessage onMessage(final ChooseInBundleMessage message, final MessageContext context) {
			EntityPlayerMP player = context.getServerHandler().playerEntity;
			player.getServerForPlayer().addScheduledTask(() -> message.apply(player));
			return null;
		}
	}
}
