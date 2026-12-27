package com.urntt.versionextra.client.bundle;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.bundle.BundleChoice;
import com.urntt.versionextra.bundle.BundleContents;
import com.urntt.versionextra.bundle.ItemBundle;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.Fraction;

/**
 * Shows what is in a bundle below its name ({@code ClientBundleTooltip}). 1.8.9's tooltips only have lines of text, so empty
 * ones keep the space free.
 */
public final class BundleTooltip {
	/** Formatting codes, which have no width, tell where the picture begins. */
	private static final String MARK = "\u00A7#\u00A7b\u00A7r";
	private static final int WIDTH = 96;
	private static final int LINE_HEIGHT = 10;
	private static final int TEXT_HEIGHT = 9;
	private static final int COLUMNS = 4;
	private static final int MOST_ROWS = 3;
	private static final int PLACE = 24;
	private static final int ITEM = 4;
	private static final int COUNT_Y = 10;
	private static final int BAR_HEIGHT = 13;
	private static final int BAR_GAP = 4;
	private static final int BAR_TEXT_Y = 3;
	private static final int FILL_WIDTH = WIDTH - 2;
	private static final int BORDER_SIZE = 12;
	private static final int FILL_SIZE = 6;
	private static final int EDGE = 2;
	private static final int NAME_X = 12;
	private static final int NAME_Y = 15;
	private static final int GRAY = 0xFFAAAAAA;
	private static final int WHITE = 0xFFFFFFFF;
	/** Tooltips are drawn at 300, above all items in a window. */
	private static final float HEIGHT = 300.0F;
	private static final ResourceLocation BORDER = picture("bundle_progressbar_border");
	private static final ResourceLocation FILL = picture("bundle_progressbar_fill");
	private static final ResourceLocation FULL = picture("bundle_progressbar_full");
	private static final ResourceLocation PLACE_BACKGROUND = picture("slot_background");
	private static final ResourceLocation CHOSEN_BACK = picture("slot_highlight_back");
	private static final ResourceLocation CHOSEN_FRONT = picture("slot_highlight_front");

	/** The bundle that a tooltip was last made for, which the game then draws at once. */
	private static ItemStack bundle;
	private static boolean isMarked;
	private static int x;
	private static int y;

	private static ResourceLocation picture(final String name) {
		return new ResourceLocation(VersionExtraMod.MOD_ID, "textures/gui/sprites/container/bundle/" + name + ".png");
	}

	/** After the lines of the game and of other mods, as the picture comes right after the name. */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onTooltip(final ItemTooltipEvent event) {
		Minecraft client = Minecraft.getMinecraft();
		if (!ItemBundle.isBundle(event.itemStack) || !client.isCallingFromMinecraftThread()) {
			return;
		}
		bundle = event.itemStack;
		int height = contentHeight(client.fontRendererObj, BundleContents.of(bundle)) + BAR_HEIGHT + 2 * BAR_GAP;
		String free = StringUtils.repeat(' ', MathHelper.ceiling_float_int((float) WIDTH / client.fontRendererObj.getCharWidth(' ')));
		List<String> lines = event.toolTip;
		int place = Math.min(1, lines.size());
		lines.addAll(place, Collections.nCopies((height + LINE_HEIGHT - 1) / LINE_HEIGHT, free));
		lines.set(place, MARK + free);
	}

	/** Called with every line that is drawn, where the picture may begin. */
	public static void findPlace(final String line, final float lineX, final float lineY) {
		// The game writes the color of ordinary lines before it.
		if (line.contains(MARK) && bundle != null) {
			isMarked = true;
			x = (int) lineX;
			y = (int) lineY;
		}
	}

	/** Called when a whole tooltip was drawn. */
	public static void draw(final int screenWidth, final int screenHeight) {
		if (!isMarked) {
			return;
		}
		// The name of the chosen stack is a tooltip too.
		isMarked = false;
		Minecraft client = Minecraft.getMinecraft();
		BundleContents contents = BundleContents.of(bundle);
		FontRenderer font = client.fontRendererObj;
		if (contents.stacks().isEmpty()) {
			RenderHelper.disableStandardItemLighting();
			GlStateManager.disableDepth();
			List<String> lines = description(font);
			for (int line = 0; line < lines.size(); line++) {
				font.drawString(lines.get(line), x, y + line * TEXT_HEIGHT, GRAY);
			}
			GlStateManager.enableDepth();
		} else {
			drawStacks(client, contents);
		}
		drawBar(client, contents, y + contentHeight(font, contents) + BAR_GAP);
		RenderHelper.enableStandardItemLighting();
		GlStateManager.enableRescaleNormal();
		GlStateManager.enableLighting();
		int chosen = BundleChoice.of(client.thePlayer, bundle);
		if (chosen >= 0 && chosen < contents.stacks().size()) {
			ItemStack stack = contents.stacks().get(chosen);
			String name = stack.getRarity().rarityColor + stack.getDisplayName();
			GuiUtils.drawHoveringText(Collections.singletonList(name), x + WIDTH / 2 - NAME_X - font.getStringWidth(name) / 2, y - NAME_Y, screenWidth,
					screenHeight, -1, font);
		}
	}

	private static int rows(final BundleContents contents) {
		return Math.min(MOST_ROWS, (contents.stacks().size() + COLUMNS - 1) / COLUMNS);
	}

	/** How high the stacks are, or the text that stands there if there are none. */
	private static int contentHeight(final FontRenderer font, final BundleContents contents) {
		return contents.stacks().isEmpty() ? description(font).size() * TEXT_HEIGHT : rows(contents) * PLACE;
	}

	/** What stands there instead of stacks, in as many lines as it needs. */
	private static List<String> description(final FontRenderer font) {
		return font.listFormattedStringToWidth(I18n.format("item.version-extra.bundle.empty_description"), WIDTH);
	}

	/** The first stack is at the end, and those that have no place are only counted. */
	private static void drawStacks(final Minecraft client, final BundleContents contents) {
		List<ItemStack> shown = contents.stacks().subList(0, contents.shownStacks());
		int chosen = BundleChoice.of(client.thePlayer, bundle);
		int rows = rows(contents);
		int first = 0;
		if (contents.stacks().size() > COLUMNS * MOST_ROWS) {
			int hidden = contents.stacks().stream().skip(shown.size()).mapToInt(stack -> stack.stackSize).sum();
			String count = "+" + hidden;
			RenderHelper.disableStandardItemLighting();
			GlStateManager.disableDepth();
			client.fontRendererObj.drawStringWithShadow(count, x + WIDTH - PLACE / 2 - client.fontRendererObj.getStringWidth(count) / 2,
					y + (rows - 1) * PLACE + COUNT_Y, WHITE);
			GlStateManager.enableDepth();
			first = 1;
		}
		for (int index = 0; index < shown.size(); index++) {
			// They fill the rows from the lower right, and the last of them is the newest.
			int place = index + first;
			int left = x + WIDTH - (place % COLUMNS + 1) * PLACE;
			int top = y + (rows - 1 - place / COLUMNS) * PLACE;
			int stack = shown.size() - 1 - index;
			drawStack(client, shown.get(stack), left, top, stack == chosen);
		}
	}

	private static void drawStack(final Minecraft client, final ItemStack stack, final int left, final int top, final boolean isChosen) {
		drawPicture(client, isChosen ? CHOSEN_BACK : PLACE_BACKGROUND, left, top);
		RenderItem renderer = client.getRenderItem();
		float height = renderer.zLevel;
		renderer.zLevel = HEIGHT;
		RenderHelper.enableGUIStandardItemLighting();
		GlStateManager.enableRescaleNormal();
		GlStateManager.enableDepth();
		renderer.renderItemAndEffectIntoGUI(stack, left + ITEM, top + ITEM);
		renderer.renderItemOverlayIntoGUI(client.fontRendererObj, stack, left + ITEM, top + ITEM, null);
		renderer.zLevel = height;
		if (isChosen) {
			drawPicture(client, CHOSEN_FRONT, left, top);
		}
	}

	private static void startPicture(final Minecraft client, final ResourceLocation picture) {
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		client.getTextureManager().bindTexture(picture);
	}

	private static void drawPicture(final Minecraft client, final ResourceLocation picture, final int left, final int top) {
		startPicture(client, picture);
		Gui.drawModalRectWithCustomSizedTexture(left, top, 0.0F, 0.0F, PLACE, PLACE, PLACE, PLACE);
		GlStateManager.enableDepth();
	}

	private static void drawBar(final Minecraft client, final BundleContents contents, final int top) {
		int width = MathHelper.clamp_int(contents.weight().multiplyBy(Fraction.getFraction(FILL_WIDTH, 1)).intValue(), 0, FILL_WIDTH);
		drawStretched(client, contents.isFull() ? FULL : FILL, x + 1, top, width, FILL_SIZE);
		drawStretched(client, BORDER, x, top, WIDTH, BORDER_SIZE);
		if (contents.stacks().isEmpty() || contents.isFull()) {
			String translated = I18n.format(contents.isFull() ? "item.version-extra.bundle.full" : "item.version-extra.bundle.empty");
			client.fontRendererObj.drawStringWithShadow(translated, x + (WIDTH - client.fontRendererObj.getStringWidth(translated)) / 2, top + BAR_TEXT_Y,
					WHITE);
		}
		GlStateManager.enableDepth();
	}

	/** Draws a square picture as high as the bar, whose edges keep their size ({@code nine_slice}). */
	private static void drawStretched(final Minecraft client, final ResourceLocation picture, final int left, final int top, final int width,
			final int size) {
		if (width <= 0) {
			return;
		}
		startPicture(client, picture);
		// Less than two edges leave no room for what is between them.
		int edge = Math.min(EDGE, width / 2);
		int[] fromX = {0, edge, size - edge, size};
		int[] fromY = {0, EDGE, size - EDGE, size};
		int[] toX = {0, edge, width - edge, width};
		int[] toY = {0, EDGE, BAR_HEIGHT - EDGE, BAR_HEIGHT};
		for (int column = 0; column < fromX.length - 1; column++) {
			for (int row = 0; row < fromY.length - 1; row++) {
				if (toX[column + 1] > toX[column]) {
					Gui.drawScaledCustomSizeModalRect(left + toX[column], top + toY[row], fromX[column], fromY[row], fromX[column + 1] - fromX[column],
							fromY[row + 1] - fromY[row], toX[column + 1] - toX[column], toY[row + 1] - toY[row], size, size);
				}
			}
		}
	}
}
