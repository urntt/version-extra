package com.urntt.versionextra.client.item;

import com.urntt.versionextra.cooldown.Cooldowns;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Covers items in the interface that the player cannot use yet, less and less from the top ({@code itemCooldown}). */
public final class CooldownOverlay {
	private static final int SIZE = 16;
	private static final int COLOR = 0x7FFFFFFF;

	private static float partialTicks;

	@SubscribeEvent
	public void onFrame(final TickEvent.RenderTickEvent event) {
		partialTicks = event.renderTickTime;
	}

	public static void draw(final ItemStack stack, final int x, final int y) {
		EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
		float remaining = player == null || stack == null ? 0.0F : Cooldowns.remaining(player, stack.getItem(), partialTicks);
		if (remaining <= 0.0F) {
			return;
		}
		int top = y + MathHelper.floor_float(SIZE * (1.0F - remaining));
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		Gui.drawRect(x, top, x + SIZE, top + MathHelper.ceiling_float_int(SIZE * remaining), COLOR);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.enableLighting();
		GlStateManager.enableDepth();
	}
}
