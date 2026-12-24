package com.urntt.versionextra.client.gui;

import com.urntt.versionextra.mixin.client.trim.ArmorStandAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** The armor stand of a smithing table that wears what comes out. */
final class ResultStand {
	private static final float SCALE = 25.0F;
	/** How far it is in front of the window. */
	private static final float DEPTH = 50.0F;
	private static final float YAW = 210.0F;
	private static final float PITCH = 25.0F;
	private static final int SLOTS = 5;

	private EntityArmorStand stand;

	/** Draws it with its middle at the given place. */
	void draw(final World world, final ItemStack result, final int x, final int y) {
		if (this.stand == null) {
			this.stand = create(world);
		}
		for (int slot = 0; slot < SLOTS; slot++) {
			this.stand.setCurrentItemOrArmor(slot, null);
		}
		if (result != null) {
			// Everything but armor goes into the hand.
			this.stand.setCurrentItemOrArmor(result.getItem() instanceof ItemArmor ? EntityLiving.getArmorPosition(result) : 0, result);
		}
		GlStateManager.enableColorMaterial();
		GlStateManager.enableDepth();
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, DEPTH);
		GlStateManager.scale(SCALE, SCALE, -SCALE);
		GlStateManager.translate(0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(PITCH, 1.0F, 0.0F, 0.0F);
		GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
		RenderHelper.enableStandardItemLighting();
		RenderManager manager = Minecraft.getMinecraft().getRenderManager();
		manager.setRenderShadow(false);
		manager.renderEntityWithPosYaw(this.stand, 0.0, 0.0, 0.0, 0.0F, 1.0F);
		manager.setRenderShadow(true);
		GlStateManager.popMatrix();
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableRescaleNormal();
		GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
		GlStateManager.disableTexture2D();
		GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
	}

	private static EntityArmorStand create(final World world) {
		EntityArmorStand stand = new EntityArmorStand(world);
		((ArmorStandAccessor) stand).versionextra$setShowArms(true);
		((ArmorStandAccessor) stand).versionextra$setNoBasePlate(true);
		stand.prevRenderYawOffset = YAW;
		stand.renderYawOffset = YAW;
		stand.prevRotationYawHead = YAW;
		stand.rotationYawHead = YAW;
		return stand;
	}
}
