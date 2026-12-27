package com.urntt.versionextra.client.bundle;

import com.urntt.versionextra.bundle.BundleChoice;
import com.urntt.versionextra.bundle.BundleContents;
import com.urntt.versionextra.bundle.ItemBundle;
import com.urntt.versionextra.network.ChooseInBundleMessage;
import com.urntt.versionextra.network.ExtraNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Mouse;

/** Chooses a stack in the bundle that the mouse points at with the wheel ({@code BundleMouseActions}). */
public final class BundleWheel {
	/** Where a stack is chosen, or {@code null}. */
	private Slot slot;

	@SubscribeEvent
	public void onMouse(final GuiScreenEvent.MouseInputEvent.Pre event) {
		int wheel = Integer.signum(Mouse.getEventDWheel());
		if (wheel == 0 || !(event.gui instanceof GuiContainer)) {
			return;
		}
		Slot pointedAt = ((GuiContainer) event.gui).getSlotUnderMouse();
		ItemStack bundle = pointedAt == null ? null : pointedAt.getStack();
		if (!ItemBundle.isBundle(bundle)) {
			return;
		}
		int count = BundleContents.of(bundle).shownStacks();
		if (count == 0) {
			return;
		}
		int choice = BundleChoice.of(Minecraft.getMinecraft().thePlayer, bundle);
		int next = Math.floorMod(Math.max(choice - wheel, BundleChoice.NONE), count);
		if (next != choice) {
			this.slot = pointedAt;
			choose(pointedAt, next);
		}
		event.setCanceled(true);
	}

	/** Ends the choice once the mouse points at something else. */
	@SubscribeEvent
	public void onTick(final TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END || this.slot == null) {
			return;
		}
		GuiScreen screen = Minecraft.getMinecraft().currentScreen;
		if (!(screen instanceof GuiContainer) || ((GuiContainer) screen).getSlotUnderMouse() != this.slot) {
			Slot last = this.slot;
			this.slot = null;
			if (Minecraft.getMinecraft().thePlayer != null) {
				choose(last, BundleChoice.NONE);
			}
		}
	}

	private static void choose(final Slot slot, final int index) {
		EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
		if (ItemBundle.isBundle(slot.getStack())) {
			BundleChoice.set(player, slot.getStack(), index);
		}
		ExtraNetwork.sendToServer(new ChooseInBundleMessage(slot.slotNumber, index));
	}
}
