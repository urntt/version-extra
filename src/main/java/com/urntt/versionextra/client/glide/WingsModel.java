package com.urntt.versionextra.client.glide;

import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.glide.GlidingPlayer;
import com.urntt.versionextra.glide.WingAngles;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The two wings of an elytra ({@code ElytraModel}). */
@SideOnly(Side.CLIENT)
final class WingsModel extends ModelBase {
	private static final int TEXTURE_X = 22;
	private static final int WIDTH = 10;
	private static final int LENGTH = 20;
	private static final int DEPTH = 2;
	private static final float THICKER = 1.0F;
	/** How far from the spine a wing starts, and how far down it is on a sneaking back. */
	private static final float SHOULDER = 5.0F;
	private static final float SNEAKING_DOWN = 3.0F;
	private static final float CHILD_SCALE = 0.5F;
	private static final float CHILD_DOWN = 24.0F;

	private final ModelRenderer left = new ModelRenderer(this, TEXTURE_X, 0);
	private final ModelRenderer right = new ModelRenderer(this, TEXTURE_X, 0);

	WingsModel() {
		this.left.addBox(-WIDTH, 0.0F, 0.0F, WIDTH, LENGTH, DEPTH, THICKER);
		this.right.mirror = true;
		this.right.addBox(0.0F, 0.0F, 0.0F, WIDTH, LENGTH, DEPTH, THICKER);
		this.left.setRotationPoint(SHOULDER, 0.0F, 0.0F);
		this.right.setRotationPoint(-SHOULDER, 0.0F, 0.0F);
	}

	@Override
	public void setLivingAnimations(final EntityLivingBase wearer, final float limbSwing, final float limbSwingAmount,
			final float partialTicks) {
		boolean isPlayer = wearer instanceof GlidingPlayer;
		WingAngles angles = isPlayer ? ((GlidingPlayer) wearer).versionextra$glide().wings() : WingAngles.FOLDED;
		float down = isPlayer && wearer.isSneaking() && !Gliding.isGliding(wearer) ? SNEAKING_DOWN : 0.0F;
		place(this.left, down, angles.pitch(partialTicks), angles.yaw(partialTicks), angles.roll(partialTicks));
		place(this.right, down, angles.pitch(partialTicks), -angles.yaw(partialTicks), -angles.roll(partialTicks));
	}

	private static void place(final ModelRenderer wing, final float down, final float pitch, final float yaw, final float roll) {
		wing.rotationPointY = down;
		wing.rotateAngleX = pitch;
		wing.rotateAngleY = yaw;
		wing.rotateAngleZ = roll;
	}

	@Override
	public void render(final Entity wearer, final float limbSwing, final float limbSwingAmount, final float age, final float headYaw,
			final float headPitch, final float scale) {
		GlStateManager.pushMatrix();
		if (this.isChild) {
			GlStateManager.scale(CHILD_SCALE, CHILD_SCALE, CHILD_SCALE);
			GlStateManager.translate(0.0F, CHILD_DOWN * scale, 0.0F);
		}
		this.left.render(scale);
		this.right.render(scale);
		GlStateManager.popMatrix();
	}
}
