package com.urntt.versionextra.client.wind;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.wind.EntityWindCharge;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Draws wind charges: a core and two flat boxes of wind around it, which turn the other way ({@code WindChargeRenderer}). */
public final class WindChargeRenderer extends Render<EntityWindCharge> {
	private static final ResourceLocation TEXTURE = new ResourceLocation(VersionExtraMod.MOD_ID, "textures/entity/projectiles/wind_charge.png");
	private static final float PIXEL = 0.0625F;
	/** How far the picture moves over the boxes in a tick. */
	private static final float FLOW = 0.03F;

	private final Model model = new Model();

	public WindChargeRenderer(final RenderManager manager) {
		super(manager);
	}

	@Override
	public void doRender(final EntityWindCharge charge, final double x, final double y, final double z, final float yaw, final float partialTicks) {
		float age = charge.ticksExisted + partialTicks;
		GlStateManager.pushMatrix();
		GlStateManager.translate((float) x, (float) y, (float) z);
		this.bindEntityTexture(charge);
		GlStateManager.matrixMode(GL11.GL_TEXTURE);
		GlStateManager.pushMatrix();
		GlStateManager.loadIdentity();
		GlStateManager.translate(age * FLOW % 1.0F, 0.0F, 0.0F);
		GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
		GlStateManager.disableLighting();
		GlStateManager.disableCull();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.model.draw(age);
		GlStateManager.enableCull();
		GlStateManager.enableLighting();
		GlStateManager.disableBlend();
		GlStateManager.matrixMode(GL11.GL_TEXTURE);
		GlStateManager.popMatrix();
		GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		GlStateManager.popMatrix();
		super.doRender(charge, x, y, z, yaw, partialTicks);
	}

	@Override
	protected ResourceLocation getEntityTexture(final EntityWindCharge charge) {
		return TEXTURE;
	}

	private static final class Model extends ModelBase {
		private static final float TURN = (float) Math.toRadians(16.0);

		private final ModelRenderer wind;
		private final ModelRenderer core;

		private Model() {
			this.textureWidth = 64;
			this.textureHeight = 32;
			this.wind = new ModelRenderer(this);
			this.wind.setTextureOffset(15, 20).addBox(-4.0F, -1.0F, -4.0F, 8, 2, 8);
			this.wind.setTextureOffset(0, 9).addBox(-3.0F, -2.0F, -3.0F, 6, 4, 6);
			this.core = new ModelRenderer(this, 0, 0);
			this.core.addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4);
		}

		private void draw(final float age) {
			this.wind.rotateAngleY = age * TURN;
			this.core.rotateAngleY = -age * TURN;
			this.wind.render(PIXEL);
			this.core.render(PIXEL);
		}
	}
}
