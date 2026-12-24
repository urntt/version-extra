package com.urntt.versionextra.client.totem;

import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.item.ItemTotem;
import com.urntt.versionextra.sound.ExtraSounds;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * What a client shows when a totem of undying saves someone: sparks and a sound, and for its own player the totem itself, which
 * comes close while it turns ({@code ScreenEffectRenderer.renderItemActivationAnimation}).
 */
@SideOnly(Side.CLIENT)
public final class TotemAnimation {
	private static final int TICKS = 40;
	private static final float LARGEST_OFFSET = 0.3F;
	private static final float SCALE = 0.8F;
	private static final float FARTHEST = -10.0F;
	private static final float APPROACH = 9.0F;
	private static final float TURN = 900.0F;
	private static final float WOBBLE = 6.0F;
	private static final float WOBBLES = 8.0F;
	private static final float FULL_LIGHT = 240.0F;

	/** What is shown, or {@code null}. */
	private static ItemStack shown;
	private static int ticksLeft;
	private static float offsetX;
	private static float offsetY;

	/** @param entity {@code null} if this client does not know them */
	public static void start(final Entity entity) {
		if (entity == null) {
			return;
		}
		TotemParticles.start(entity);
		entity.worldObj.playSound(entity.posX, entity.posY, entity.posZ, ExtraSounds.TOTEM_USE, 1.0F, 1.0F, false);
		if (entity == Minecraft.getMinecraft().thePlayer) {
			Random random = entity.worldObj.rand;
			shown = totem();
			ticksLeft = TICKS;
			offsetX = random.nextFloat() * 2.0F - 1.0F;
			offsetY = random.nextFloat() * 2.0F - 1.0F;
		}
	}

	/** The totem that saved the player, which may still be in their hand here. */
	private static ItemStack totem() {
		Minecraft client = Minecraft.getMinecraft();
		for (ItemStack stack : new ItemStack[] {client.thePlayer.getHeldItem(), Hands.get().offhand(client.thePlayer)}) {
			if (stack != null && stack.getItem() instanceof ItemTotem) {
				return stack.copy();
			}
		}
		return new ItemStack(ExtraItems.TOTEM);
	}

	@SubscribeEvent
	public void onTick(final TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END || shown == null) {
			return;
		}
		Minecraft client = Minecraft.getMinecraft();
		if (client.theWorld == null) {
			shown = null;
		} else if (!client.isGamePaused() && --ticksLeft <= 0) {
			shown = null;
		}
	}

	/** Called where the game draws the player's own hand, after it has done so. */
	public static void draw(final float partialTicks) {
		Minecraft client = Minecraft.getMinecraft();
		if (shown == null || client.gameSettings.hideGUI) {
			return;
		}
		float part = (TICKS - ticksLeft + partialTicks) / TICKS;
		float turn = progress(part) * (float) Math.PI;
		float near = MathHelper.sin(turn);
		float aside = LARGEST_OFFSET * MathHelper.abs(MathHelper.sin(turn * 2.0F));
		float wobble = WOBBLE * MathHelper.cos(part * WOBBLES);
		GlStateManager.pushMatrix();
		GlStateManager.loadIdentity();
		GlStateManager.translate(offsetX * aside * client.displayWidth / client.displayHeight, offsetY * aside, FARTHEST + APPROACH * near);
		GlStateManager.scale(SCALE, SCALE, SCALE);
		GlStateManager.rotate(TURN * MathHelper.abs(near), 0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(wobble, 1.0F, 0.0F, 0.0F);
		GlStateManager.rotate(wobble, 0.0F, 0.0F, 1.0F);
		// The newer game's place for items in frames turns them around.
		GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
		RenderHelper.enableStandardItemLighting();
		GlStateManager.enableRescaleNormal();
		client.entityRenderer.enableLightmap();
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, FULL_LIGHT, FULL_LIGHT);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		client.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
		client.getRenderItem().renderItem(shown, ItemCameraTransforms.TransformType.FIXED);
		client.entityRenderer.disableLightmap();
		GlStateManager.disableRescaleNormal();
		RenderHelper.disableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	/** The totem comes fast, stays for a while, and leaves fast. */
	static float progress(final float part) {
		return part * (4.0F + part * (-13.8F + part * (25.5F + part * (-24.95F + part * 10.25F))));
	}
}
