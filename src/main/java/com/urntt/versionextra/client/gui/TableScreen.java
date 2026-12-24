package com.urntt.versionextra.client.gui;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.gui.TableContainer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;

/** The screen of a {@link TableContainer}. */
public abstract class TableScreen extends GuiContainer {
	private static final int TEXT_COLOR = 0x404040;
	private static final int INVENTORY_TITLE_X = 8;
	private static final int INVENTORY_TITLE_Y = 72;
	protected static final int ERROR_WIDTH = 28;
	protected static final int ERROR_HEIGHT = 21;

	private final ResourceLocation background;
	private final ResourceLocation error;
	private final InventoryPlayer inventory;

	/** The {@code name} is that of the window's textures. */
	protected TableScreen(final TableContainer window, final InventoryPlayer inventory, final String name) {
		super(window);
		this.inventory = inventory;
		this.background = texture("container/" + name);
		this.error = texture("sprites/container/" + name + "/error");
	}

	protected static ResourceLocation texture(final String name) {
		return new ResourceLocation(VersionExtraMod.MOD_ID, "textures/gui/" + name + ".png");
	}

	/** Whether what is in the slots gives nothing, for which the arrow is crossed out. */
	protected abstract boolean isUseless();

	protected abstract int errorX();

	protected abstract int errorY();

	@Override
	protected void drawGuiContainerBackgroundLayer(final float partialTicks, final int mouseX, final int mouseY) {
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.mc.getTextureManager().bindTexture(this.background);
		this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);
		if (this.isUseless()) {
			this.drawPicture(this.error, this.guiLeft + this.errorX(), this.guiTop + this.errorY(), ERROR_WIDTH, ERROR_HEIGHT, 1.0F);
		}
	}

	/** Draws a whole texture. */
	protected final void drawPicture(final ResourceLocation picture, final int x, final int y, final int width, final int height, final float alpha) {
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
		this.mc.getTextureManager().bindTexture(picture);
		Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, width, height, width, height);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.disableBlend();
	}

	protected final void drawTitles(final String titleKey, final int x, final int y) {
		this.fontRendererObj.drawString(I18n.format(titleKey), x, y, TEXT_COLOR);
		this.fontRendererObj.drawString(this.inventory.getDisplayName().getUnformattedText(), INVENTORY_TITLE_X, INVENTORY_TITLE_Y, TEXT_COLOR);
	}
}
