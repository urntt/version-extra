package com.urntt.versionextra.client.trident;

import com.urntt.versionextra.client.item.ItemModels;
import com.urntt.versionextra.enchantment.ExtraEnchantment;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.trident.EntityTrident;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** Draws tridents in the air and in the ground ({@code ThrownTridentRenderer}), as the shape that players hold. */
public final class TridentRenderer extends Render<EntityTrident> {
	private static final ModelResourceLocation SHAPE = ItemModels.of("trident_in_hand");
	/** The game draws items at half their size. */
	private static final float SCALE = 2.0F;

	private final ItemStack plain = new ItemStack(ExtraItems.TRIDENT);
	private final ItemStack glinting = new ItemStack(ExtraItems.TRIDENT);

	public TridentRenderer(final RenderManager manager) {
		super(manager);
		this.glinting.addEnchantment(ExtraEnchantment.LOYALTY, 1);
	}

	@Override
	public void doRender(final EntityTrident trident, final double x, final double y, final double z, final float yaw, final float partialTicks) {
		GlStateManager.pushMatrix();
		GlStateManager.translate((float) x, (float) y, (float) z);
		GlStateManager.enableRescaleNormal();
		GlStateManager.rotate(between(trident.prevRotationYaw, trident.rotationYaw, partialTicks) - 90.0F, 0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(between(trident.prevRotationPitch, trident.rotationPitch, partialTicks) + 90.0F, 0.0F, 0.0F, 1.0F);
		// The shape is upside down in its file, and a block above the middle of the trident.
		GlStateManager.rotate(180.0F, 1.0F, 0.0F, 0.0F);
		GlStateManager.translate(0.5F, -0.5F, 0.5F);
		GlStateManager.scale(SCALE, SCALE, SCALE);
		this.bindTexture(TextureMap.locationBlocksTexture);
		RenderItem items = Minecraft.getMinecraft().getRenderItem();
		items.renderItem(trident.isGlinting() ? this.glinting : this.plain, items.getItemModelMesher().getModelManager().getModel(SHAPE));
		GlStateManager.disableRescaleNormal();
		GlStateManager.popMatrix();
		super.doRender(trident, x, y, z, yaw, partialTicks);
	}

	private static float between(final float before, final float now, final float partialTicks) {
		return before + (now - before) * partialTicks;
	}

	@Override
	protected ResourceLocation getEntityTexture(final EntityTrident trident) {
		return TextureMap.locationBlocksTexture;
	}
}
