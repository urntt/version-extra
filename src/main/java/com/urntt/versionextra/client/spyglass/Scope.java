package com.urntt.versionextra.client.spyglass;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.spyglass.ItemSpyglass;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;

/** What the player sees through a spyglass: everything ten times as large, in a round picture ({@code Hud}). */
public final class Scope {
	private static final ResourceLocation PICTURE = new ResourceLocation(VersionExtraMod.MOD_ID, "textures/misc/spyglass_scope.png");
	private static final float ZOOM = 0.1F;
	/** 1.8.9 goes half of the way to another field of view in each tick. */
	private static final float ZOOM_SPEED = 0.5F;
	/** How large the picture is at first and in the end, compared to the shorter side of the screen, and how fast it grows. */
	private static final float SMALLEST = 0.5F;
	private static final float LARGEST = 1.125F;
	private static final float GROWTH = 0.5F;
	private static final int BLACK = 0xFF000000;
	/** 1.8.9 turns the player eight times as fast as this. */
	private static final float MOUSE_SPEED = 1.0F;
	/** Swirls of potions that are closer than this would cover everything. */
	private static final double CLEAR_DISTANCE = 3.0;
	/** OptiFine's setting that lets the field of view stay as it is. */
	private static final Field DYNAMIC_FOV = findDynamicFov();

	private static float previousZoom = 1.0F;
	private static float zoom = 1.0F;
	private float size = SMALLEST;
	private double lastFrame;

	/** Whether the player looks through a spyglass and sees what is in it. */
	public static boolean isInView() {
		Minecraft client = Minecraft.getMinecraft();
		return client.gameSettings.thirdPersonView == 0 && client.thePlayer != null && ItemSpyglass.isScoping(client.thePlayer);
	}

	private static Field findDynamicFov() {
		try {
			return GameSettings.class.getField("ofDynamicFov");
		} catch (NoSuchFieldException e) {
			return null;
		}
	}

	/** Whether the game leaves out what players do to their field of view. */
	private static boolean keepsFov() {
		try {
			return DYNAMIC_FOV != null && !DYNAMIC_FOV.getBoolean(Minecraft.getMinecraft().gameSettings);
		} catch (IllegalAccessException e) {
			LogManager.getLogger(VersionExtraMod.MOD_ID).error("OptiFine's setting of the field of view cannot be read", e);
			return false;
		}
	}

	/** Instead of what running and flying do. */
	@SubscribeEvent(priority = EventPriority.LOW)
	public void onFov(final FOVUpdateEvent event) {
		if (event.entity == Minecraft.getMinecraft().thePlayer && isInView()) {
			event.newfov = ZOOM;
		}
	}

	@SubscribeEvent
	public void onTick(final TickEvent.ClientTickEvent event) {
		if (event.phase == TickEvent.Phase.END) {
			previousZoom = zoom;
			zoom += ((isInView() ? ZOOM : 1.0F) - zoom) * ZOOM_SPEED;
		}
	}

	/** The field of view to draw the world with, instead of {@code fov}, which has the zoom in it unless the game leaves it out. */
	public static float fov(final float fov, final float partialTicks) {
		return keepsFov() ? fov * (previousZoom + (zoom - previousZoom) * partialTicks) : fov;
	}

	/** How fast the mouse turns the player, instead of {@code vanilla}; the cinematic camera is as fast as ever. */
	public static float mouseSpeed(final float vanilla) {
		return isInView() && !Minecraft.getMinecraft().gameSettings.smoothCamera ? MOUSE_SPEED : vanilla;
	}

	/** Whether something at a place is in the way of the player who looks through a spyglass. */
	public static boolean hides(final double x, final double y, final double z) {
		if (!isInView()) {
			return false;
		}
		Entity player = Minecraft.getMinecraft().thePlayer;
		return player.getDistanceSq(x, y - player.getEyeHeight(), z) <= CLEAR_DISTANCE * CLEAR_DISTANCE;
	}

	/** Instead of a pumpkin on the head. */
	@SubscribeEvent
	public void onOverlay(final RenderGameOverlayEvent.Pre event) {
		if (event.type != RenderGameOverlayEvent.ElementType.HELMET) {
			return;
		}
		EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
		double now = player.ticksExisted + (double) event.partialTicks;
		if (isInView()) {
			float ticks = MathHelper.clamp_float((float) (now - this.lastFrame), 0.0F, 1.0F / GROWTH);
			this.size += (LARGEST - this.size) * GROWTH * ticks;
			event.setCanceled(true);
			draw(event.resolution, this.size);
		} else {
			this.size = SMALLEST;
		}
		this.lastFrame = now;
	}

	private static void draw(final ScaledResolution screen, final float size) {
		int width = screen.getScaledWidth();
		int height = screen.getScaledHeight();
		int side = MathHelper.floor_float(Math.min(width, height) * size);
		int left = (width - side) / 2;
		int top = (height - side) / 2;
		GlStateManager.disableDepth();
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.disableAlpha();
		Minecraft.getMinecraft().getTextureManager().bindTexture(PICTURE);
		Gui.drawModalRectWithCustomSizedTexture(left, top, 0.0F, 0.0F, side, side, side, side);
		Gui.drawRect(0, top + side, width, height, BLACK);
		Gui.drawRect(0, 0, width, top, BLACK);
		Gui.drawRect(0, top, left, top + side, BLACK);
		Gui.drawRect(left + side, top, width, top + side, BLACK);
		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.enableAlpha();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}
}
