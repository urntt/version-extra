package com.urntt.versionextra.client.gui;

import com.urntt.versionextra.furnace.ContainerFastFurnace;
import com.urntt.versionextra.furnace.FastFurnace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.gui.inventory.GuiFurnace;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.world.IInteractionObject;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Shows the windows of blast furnaces and smokers as a furnace's. 1.8.9 shows windows that it does not know as a chest's. */
public final class FurnaceScreens {
	@SubscribeEvent
	public void onOpen(final GuiOpenEvent event) {
		if (!(event.gui instanceof GuiChest)) {
			return;
		}
		IInventory window = ((ContainerChest) ((GuiChest) event.gui).inventorySlots).getLowerChestInventory();
		if (!(window instanceof IInteractionObject)) {
			return;
		}
		for (FastFurnace kind : FastFurnace.values()) {
			if (kind.window().equals(((IInteractionObject) window).getGuiID())) {
				InventoryPlayer inventory = Minecraft.getMinecraft().thePlayer.inventory;
				GuiFurnace screen = new GuiFurnace(inventory, window);
				screen.inventorySlots = new ContainerFastFurnace(inventory, window, kind);
				event.gui = screen;
			}
		}
	}
}
