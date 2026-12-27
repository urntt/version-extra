package com.urntt.versionextra.client.trident;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.trident.SpinAttack;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

/** The whirl around players whom Riptide throws, and how they turn in it ({@code SpinAttackEffectLayer} and {@code LivingEntityRenderer}). */
public final class SpinLayer implements LayerRenderer<AbstractClientPlayer> {
	private static final ResourceLocation TEXTURE =
			new ResourceLocation(VersionExtraMod.MOD_ID, "textures/entity/trident/trident_riptide.png");
	private static final int BOXES = 2;
	/** By how many degrees the body turns in a tick. */
	private static final float BODY_SPEED = -75.0F;
	private static final float SPEED = -45.0F;
	private static final float MORE_SPEED = -5.0F;
	private static final float SCALE = 0.75F;

	private final RenderPlayer renderer;
	private final ModelRenderer[] boxes = new ModelRenderer[BOXES];

	private SpinLayer(final RenderPlayer renderer) {
		this.renderer = renderer;
		ModelBase model = new ModelBase() { };
		model.textureWidth = 64;
		model.textureHeight = 64;
		for (int box = 0; box < BOXES; box++) {
			this.boxes[box] = new ModelRenderer(model, 0, 0).addBox(-8.0F, -9.6F + 9.6F * box, -8.0F, 16, 32, 16);
		}
	}

	public static void add(final RenderManager manager) {
		manager.getSkinMap().values().forEach(renderer -> renderer.addLayer(new SpinLayer(renderer)));
	}

	/** Lays the body of {@code player} down and turns it, in the frame of a standing player who looks south. */
	public static void lay(final EntityPlayer player, final float age, final float partialTicks) {
		if (SpinAttack.isActive(player)) {
			float pitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * partialTicks;
			GlStateManager.rotate(-90.0F - pitch, 1.0F, 0.0F, 0.0F);
			GlStateManager.rotate(age * BODY_SPEED, 0.0F, 1.0F, 0.0F);
		}
	}

	@Override
	public void doRenderLayer(final AbstractClientPlayer player, final float limbSwing, final float limbSwingAmount, final float partialTicks,
			final float age, final float headYaw, final float headPitch, final float scale) {
		if (!SpinAttack.isActive(player)) {
			return;
		}
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.renderer.bindTexture(TEXTURE);
		for (int box = 0; box < BOXES; box++) {
			float size = SCALE * (box + 1);
			GlStateManager.pushMatrix();
			GlStateManager.scale(size, size, size);
			GlStateManager.rotate(age * (SPEED + MORE_SPEED * (box + 1)), 0.0F, 1.0F, 0.0F);
			this.boxes[box].render(scale);
			GlStateManager.popMatrix();
		}
	}

	@Override
	public boolean shouldCombineTextures() {
		return false;
	}
}
