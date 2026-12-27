package com.urntt.versionextra.client.bundle;

import com.urntt.versionextra.bundle.BundleChoice;
import com.urntt.versionextra.bundle.BundleContents;
import com.urntt.versionextra.bundle.ItemBundle;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import org.apache.commons.lang3.math.Fraction;

/** A bundle in the interface: with a bar that tells how full it is, and open with the chosen stack in it. */
public final class BundleIcon {
	private static final int BAR_X = 2;
	private static final int BAR_Y = 13;
	private static final int BAR_WIDTH = 13;
	private static final int BAR_STEPS = 12;
	private static final int BLACK = 0xFF000000;
	private static final int BLUE = 0xFF7087FF;
	private static final int RED = 0xFFFF5454;
	/** How far the two halves of an open bundle are from the stack between them. */
	private static final float DEPTH = 16.0F;

	private static Part part = Part.CLOSED;

	private BundleIcon() {
	}

	/** What is just drawn of a bundle: only in the interface something else than the whole one. */
	public static Part part() {
		return part;
	}

	/** Draws {@code stack} if it is a bundle in which the player chose something; otherwise, the game does it. */
	public static boolean drawOpen(final RenderItem renderer, final ItemStack stack, final int x, final int y) {
		if (part != Part.CLOSED || !ItemBundle.isBundle(stack) || Minecraft.getMinecraft().thePlayer == null) {
			return false;
		}
		int choice = BundleChoice.of(Minecraft.getMinecraft().thePlayer, stack);
		List<ItemStack> stacks = BundleContents.of(stack).stacks();
		if (choice < 0 || choice >= stacks.size()) {
			return false;
		}
		drawPart(renderer, stack, x, y, Part.BACK, -DEPTH);
		renderer.renderItemIntoGUI(stacks.get(choice), x, y);
		drawPart(renderer, stack, x, y, Part.FRONT, DEPTH);
		return true;
	}

	private static void drawPart(final RenderItem renderer, final ItemStack stack, final int x, final int y, final Part drawn, final float depth) {
		float height = renderer.zLevel;
		part = drawn;
		renderer.zLevel += depth;
		try {
			renderer.renderItemIntoGUI(stack, x, y);
		} finally {
			part = Part.CLOSED;
			renderer.zLevel = height;
		}
	}

	public static void drawBar(final ItemStack stack, final int x, final int y) {
		if (!ItemBundle.isBundle(stack)) {
			return;
		}
		BundleContents contents = BundleContents.of(stack);
		if (contents.weight().compareTo(Fraction.ZERO) <= 0) {
			return;
		}
		int width = Math.min(1 + contents.weight().multiplyBy(Fraction.getFraction(BAR_STEPS, 1)).intValue(), BAR_WIDTH);
		int left = x + BAR_X;
		int top = y + BAR_Y;
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		Gui.drawRect(left, top, left + BAR_WIDTH, top + 2, BLACK);
		Gui.drawRect(left, top, left + MathHelper.clamp_int(width, 0, BAR_WIDTH), top + 1, contents.isFull() ? RED : BLUE);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.enableLighting();
		GlStateManager.enableDepth();
	}

	/** Which picture of a bundle is drawn. */
	public enum Part {
		CLOSED(""),
		BACK("_open_back"),
		FRONT("_open_front");

		private final String suffix;

		Part(final String suffix) {
			this.suffix = suffix;
		}

		/** What the name of its model has after that of the item. */
		public String suffix() {
			return this.suffix;
		}
	}
}
