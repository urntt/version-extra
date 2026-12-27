package com.urntt.versionextra.client.crossbow;

import com.urntt.versionextra.crossbow.EntityCrossbowRocket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** Draws rockets out of a crossbow, which lie on their side ({@code FireworkEntityRenderer}). */
public final class CrossbowRocketRenderer extends Render<EntityCrossbowRocket> {
	private static final float SCALE = 0.5F;
	private static final float TURNED_AROUND = 180.0F;
	private static final float ON_ITS_SIDE = 90.0F;

	private final ItemStack rocket = new ItemStack(Items.fireworks);

	public CrossbowRocketRenderer(final RenderManager manager) {
		super(manager);
	}

	@Override
	public void doRender(final EntityCrossbowRocket entity, final double x, final double y, final double z, final float yaw, final float partialTicks) {
		GlStateManager.pushMatrix();
		GlStateManager.translate((float) x, (float) y, (float) z);
		GlStateManager.enableRescaleNormal();
		GlStateManager.scale(SCALE, SCALE, SCALE);
		// To the one who looks at it, in the newer game's frame.
		GlStateManager.rotate(TURNED_AROUND - this.renderManager.playerViewY, 0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(-this.renderManager.playerViewX, 1.0F, 0.0F, 0.0F);
		GlStateManager.rotate(TURNED_AROUND, 0.0F, 0.0F, 1.0F);
		GlStateManager.rotate(TURNED_AROUND, 0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(ON_ITS_SIDE, 1.0F, 0.0F, 0.0F);
		this.bindTexture(TextureMap.locationBlocksTexture);
		Minecraft.getMinecraft().getRenderItem().renderItem(this.rocket, TransformType.GROUND);
		GlStateManager.disableRescaleNormal();
		GlStateManager.popMatrix();
		super.doRender(entity, x, y, z, yaw, partialTicks);
	}

	@Override
	protected ResourceLocation getEntityTexture(final EntityCrossbowRocket entity) {
		return TextureMap.locationBlocksTexture;
	}
}
