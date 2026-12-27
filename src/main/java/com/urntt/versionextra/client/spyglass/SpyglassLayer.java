package com.urntt.versionextra.client.spyglass;

import com.urntt.versionextra.client.item.FrameTime;
import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.hand.ItemUse;
import com.urntt.versionextra.spyglass.ItemSpyglass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

/** Draws a spyglass in front of the eye of whoever looks through it ({@code PlayerItemInHandLayer}). */
public final class SpyglassLayer implements LayerRenderer<AbstractClientPlayer> {
	private static final float PIXEL = 1.0F / 16.0F;
	/** How far 1.8.9 draws sneaking players lower, of which layers know nothing. */
	private static final float SNEAKING_DROP = 0.2F;
	/** How far a spyglass follows the head up and down. */
	private static final float MOST_UP = (float) (-Math.PI / 6.0);
	private static final float MOST_DOWN = (float) (Math.PI / 2.0);
	/** Where the newer game has things on heads. */
	private static final float HEAD_HEIGHT = 0.25F;
	private static final float HEAD_SCALE = 0.625F;
	private static final float TO_EYE = 2.5F * PIXEL;
	private static final float BELOW_MIDDLE = PIXEL;

	private final RenderPlayer renderer;

	private SpyglassLayer(final RenderPlayer renderer) {
		this.renderer = renderer;
	}

	public static void add(final RenderManager manager) {
		manager.getSkinMap().values().forEach(renderer -> renderer.addLayer(new SpyglassLayer(renderer)));
	}

	/** Whether {@code holder} has a spyglass at the eye, and so not in the hand. Someone whose arm swings does not. */
	private static boolean isAtEye(final EntityLivingBase holder) {
		return holder instanceof EntityPlayer && ItemSpyglass.isScoping((EntityPlayer) holder)
				&& holder.getSwingProgress(FrameTime.partialTicks()) <= 0.0F;
	}

	/** Whether {@code stack}, which is about to be drawn in the hand of {@code holder}, is the spyglass at their eye. */
	public static boolean hidesInHand(final ItemStack stack, final EntityLivingBase holder, final TransformType view) {
		return view == TransformType.THIRD_PERSON && stack != null && stack.getItem() instanceof ItemSpyglass && isAtEye(holder)
				&& Hands.get().drawnUseCount((EntityPlayer) holder) > 0;
	}

	@Override
	public void doRenderLayer(final AbstractClientPlayer player, final float limbSwing, final float limbSwingAmount, final float partialTicks,
			final float age, final float headYaw, final float headPitch, final float scale) {
		if (!isAtEye(player)) {
			return;
		}
		ModelRenderer head = ((ModelBiped) this.renderer.getMainModel()).bipedHead;
		float pitch = head.rotateAngleX;
		GlStateManager.pushMatrix();
		if (player.isSneaking()) {
			GlStateManager.translate(0.0F, SNEAKING_DROP, 0.0F);
		}
		head.rotateAngleX = MathHelper.clamp_float(pitch, MOST_UP, MOST_DOWN);
		head.postRender(scale);
		head.rotateAngleX = pitch;
		GlStateManager.translate(0.0F, -HEAD_HEIGHT, 0.0F);
		GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
		GlStateManager.scale(HEAD_SCALE, -HEAD_SCALE, -HEAD_SCALE);
		GlStateManager.translate(Hands.get().usesLeft(player) ? -TO_EYE : TO_EYE, -BELOW_MIDDLE, 0.0F);
		Minecraft.getMinecraft().getItemRenderer().renderItem(player, ItemUse.stack(player), TransformType.HEAD);
		GlStateManager.popMatrix();
	}

	@Override
	public boolean shouldCombineTextures() {
		return false;
	}
}
