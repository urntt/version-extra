package com.urntt.versionextra.client.gui;

import com.urntt.versionextra.grindstone.ContainerGrindstone;
import net.minecraft.entity.player.InventoryPlayer;

/** The screen of a grindstone ({@code GrindstoneScreen}). */
public final class GrindstoneScreen extends TableScreen {
	private static final int TITLE_X = 8;
	private static final int TITLE_Y = 6;
	private static final int ERROR_X = 92;
	private static final int ERROR_Y = 31;

	private final ContainerGrindstone window;

	public GrindstoneScreen(final ContainerGrindstone window, final InventoryPlayer inventory) {
		super(window, inventory, "grindstone");
		this.window = window;
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(final float partialTicks, final int mouseX, final int mouseY) {
		super.drawGuiContainerBackgroundLayer(partialTicks, mouseX, mouseY);
		if (this.window.isUseless()) {
			this.drawError(ERROR_X, ERROR_Y);
		}
	}

	@Override
	protected void drawGuiContainerForegroundLayer(final int mouseX, final int mouseY) {
		this.drawTitles("container.version-extra.grindstone_title", TITLE_X, TITLE_Y);
	}
}
