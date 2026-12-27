package com.urntt.versionextra.client.gui;

import com.urntt.versionextra.shulker.ContainerShulkerBox;
import com.urntt.versionextra.shulker.TileEntityShulkerBox;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.IInteractionObject;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** The window of a shulker box, which looks like that of a chest but is one pixel lower ({@code ShulkerBoxScreen}). */
public final class ShulkerBoxScreen extends GuiContainer {
	private static final ResourceLocation CHEST = new ResourceLocation("textures/gui/container/generic_54.png");
	private static final int TEXT_COLOR = 0x404040;
	private static final int HEIGHT = 166;
	/** How much of a chest's window is above the player's inventory with three rows of slots, and where its texture has the rest. */
	private static final int TOP = 71;
	private static final int REST = 127;
	private static final int TITLE_X = 8;
	private static final int TITLE_Y = 6;
	private static final int INVENTORY_Y = 73;

	private final IInventory box;
	private final InventoryPlayer inventory;

	private ShulkerBoxScreen(final InventoryPlayer inventory, final IInventory box) {
		super(new ContainerShulkerBox(inventory, box));
		this.box = box;
		this.inventory = inventory;
		this.ySize = HEIGHT;
	}

	@Override
	protected void drawGuiContainerForegroundLayer(final int mouseX, final int mouseY) {
		this.fontRendererObj.drawString(this.box.getDisplayName().getUnformattedText(), TITLE_X, TITLE_Y, TEXT_COLOR);
		this.fontRendererObj.drawString(this.inventory.getDisplayName().getUnformattedText(), TITLE_X, INVENTORY_Y, TEXT_COLOR);
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(final float partialTicks, final int mouseX, final int mouseY) {
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.mc.getTextureManager().bindTexture(CHEST);
		this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, TOP);
		this.drawTexturedModalRect(this.guiLeft, this.guiTop + TOP, 0, REST, this.xSize, HEIGHT - TOP);
	}

	/** Shows this window where the game would show a chest's, as it does for every window that it does not know. */
	public static final class Opener {
		@SubscribeEvent
		public void onOpen(final GuiOpenEvent event) {
			if (event.gui instanceof GuiChest) {
				IInventory window = ((ContainerChest) ((GuiChest) event.gui).inventorySlots).getLowerChestInventory();
				if (window instanceof IInteractionObject && TileEntityShulkerBox.WINDOW.equals(((IInteractionObject) window).getGuiID())) {
					event.gui = new ShulkerBoxScreen(Minecraft.getMinecraft().thePlayer.inventory, window);
				}
			}
		}
	}
}
