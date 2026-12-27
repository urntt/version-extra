package com.urntt.versionextra.client.gui;

import com.urntt.versionextra.sound.ExtraSounds;
import com.urntt.versionextra.stonecutter.ContainerStonecutter;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** The screen of a stonecutter ({@code StonecutterScreen}). No block of 1.8.9 becomes so many others that one had to scroll. */
public final class StonecutterScreen extends TableScreen {
	private static final int TITLE_X = 8;
	private static final int TITLE_Y = 5;
	/** Where the results are, how large each is, and how many are beside each other. */
	private static final int LEFT = 52;
	private static final int TOP = 15;
	private static final int WIDTH = 16;
	private static final int HEIGHT = 18;
	private static final int COLUMNS = 4;
	private static final int SCROLLER_X = 119;
	private static final int SCROLLER_WIDTH = 12;
	private static final int SCROLLER_HEIGHT = 15;
	private static final ResourceLocation RESULT = texture("sprites/container/stonecutter/recipe");
	private static final ResourceLocation POINTED_AT = texture("sprites/container/stonecutter/recipe_highlighted");
	private static final ResourceLocation CHOSEN = texture("sprites/container/stonecutter/recipe_selected");
	private static final ResourceLocation SCROLLER = texture("sprites/container/stonecutter/scroller_disabled");

	private final ContainerStonecutter window;

	public StonecutterScreen(final ContainerStonecutter window, final InventoryPlayer inventory) {
		super(window, inventory, "stonecutter");
		this.window = window;
	}

	/** Which result is at this place of the screen, or {@link ContainerStonecutter#NOTHING}. */
	private int resultAt(final int mouseX, final int mouseY) {
		for (int index = 0; index < this.window.results().size(); index++) {
			if (this.isPointInRegion(x(index), y(index), WIDTH - 1, HEIGHT - 1, mouseX, mouseY)) {
				return index;
			}
		}
		return ContainerStonecutter.NOTHING;
	}

	private static int x(final int index) {
		return LEFT + index % COLUMNS * WIDTH;
	}

	private static int y(final int index) {
		return TOP + index / COLUMNS * HEIGHT;
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(final float partialTicks, final int mouseX, final int mouseY) {
		super.drawGuiContainerBackgroundLayer(partialTicks, mouseX, mouseY);
		this.drawPicture(SCROLLER, this.guiLeft + SCROLLER_X, this.guiTop + TOP, SCROLLER_WIDTH, SCROLLER_HEIGHT, 1.0F);
		List<ItemStack> results = this.window.results();
		int pointedAt = this.resultAt(mouseX, mouseY);
		for (int index = 0; index < results.size(); index++) {
			ResourceLocation picture = index == this.window.choice() ? CHOSEN : index == pointedAt ? POINTED_AT : RESULT;
			this.drawPicture(picture, this.guiLeft + x(index), this.guiTop + y(index), WIDTH, HEIGHT, 1.0F);
		}
		RenderHelper.enableGUIStandardItemLighting();
		for (int index = 0; index < results.size(); index++) {
			this.itemRender.renderItemAndEffectIntoGUI(results.get(index), this.guiLeft + x(index), this.guiTop + y(index) + 1);
		}
		RenderHelper.disableStandardItemLighting();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	@Override
	protected void drawGuiContainerForegroundLayer(final int mouseX, final int mouseY) {
		this.drawTitles("container.version-extra.stonecutter", TITLE_X, TITLE_Y);
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
		super.drawScreen(mouseX, mouseY, partialTicks);
		int pointedAt = this.resultAt(mouseX, mouseY);
		if (pointedAt != ContainerStonecutter.NOTHING && this.mc.thePlayer.inventory.getItemStack() == null) {
			this.renderToolTip(this.window.results().get(pointedAt), mouseX, mouseY);
		}
	}

	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int button) throws IOException {
		int clicked = this.resultAt(mouseX, mouseY);
		if (clicked == ContainerStonecutter.NOTHING || button != 0) {
			super.mouseClicked(mouseX, mouseY, button);
			return;
		}
		this.mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation(ExtraSounds.STONECUTTER_SELECT), 1.0F));
		if (this.window.enchantItem(this.mc.thePlayer, clicked)) {
			this.mc.playerController.sendEnchantPacket(this.window.windowId, clicked);
		}
	}
}
