package com.urntt.versionextra.client.shulker;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.Dyes;
import com.urntt.versionextra.shulker.BlockShulkerBox;
import com.urntt.versionextra.shulker.TileEntityShulkerBox;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Draws shulker boxes, whose lid turns while it goes up ({@code ShulkerBoxRenderer}). */
public final class ShulkerBoxRenderer extends TileEntitySpecialRenderer<TileEntityShulkerBox> {
	private static final String TEXTURE = "textures/entity/shulker/shulker";
	private static final int TEXTURE_SIZE = 64;
	private static final float SCALE = 0.0625F;
	/** A little smaller than the block, so that it does not flicker with those beside it. */
	private static final float SIZE = 0.9995F;
	private static final float BOTTOM = 24.0F;
	private static final float LID_WAY = 8.0F;
	private static final float TURN = 270.0F;
	private static final float QUARTER = 90.0F;
	private static final float HALF = 180.0F;
	/** The cracks are as large as a block's pixels. */
	private static final float CRACKS = 4.0F;

	private final ModelRenderer lid;
	private final ModelRenderer base;

	public ShulkerBoxRenderer() {
		ModelBase model = new ModelBase() {
		};
		model.textureWidth = TEXTURE_SIZE;
		model.textureHeight = TEXTURE_SIZE;
		this.lid = new ModelRenderer(model, 0, 0);
		this.lid.addBox(-8.0F, -16.0F, -8.0F, 16, 12, 16);
		this.base = new ModelRenderer(model, 0, 28);
		this.base.addBox(-8.0F, -8.0F, -8.0F, 16, 8, 16);
		this.base.setRotationPoint(0.0F, BOTTOM, 0.0F);
	}

	@Override
	public void renderTileEntityAt(final TileEntityShulkerBox box, final double x, final double y, final double z, final float partialTicks,
			final int destroyStage) {
		IBlockState state = box.getWorld().getBlockState(box.getPos());
		if (!(state.getBlock() instanceof BlockShulkerBox)) {
			return;
		}
		if (destroyStage >= 0) {
			this.bindTexture(DESTROY_STAGES[destroyStage]);
			GlStateManager.matrixMode(GL11.GL_TEXTURE);
			GlStateManager.pushMatrix();
			GlStateManager.scale(CRACKS, CRACKS, 1.0F);
			GlStateManager.translate(SCALE, SCALE, SCALE);
			GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		} else {
			this.bindTexture(texture(((BlockShulkerBox) state.getBlock()).color()));
			GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		}
		GlStateManager.pushMatrix();
		GlStateManager.enableRescaleNormal();
		GlStateManager.disableCull();
		GlStateManager.translate((float) x + 0.5F, (float) y + 0.5F, (float) z + 0.5F);
		GlStateManager.scale(SIZE, SIZE, SIZE);
		turn(state.getValue(BlockShulkerBox.FACING));
		GlStateManager.scale(1.0F, -1.0F, -1.0F);
		GlStateManager.translate(0.0F, -1.0F, 0.0F);
		float openness = box.openness(partialTicks);
		this.base.render(SCALE);
		this.lid.setRotationPoint(0.0F, BOTTOM - openness * LID_WAY, 0.0F);
		this.lid.rotateAngleY = (float) Math.toRadians(TURN * openness);
		this.lid.render(SCALE);
		GlStateManager.enableCull();
		GlStateManager.disableRescaleNormal();
		GlStateManager.popMatrix();
		if (destroyStage >= 0) {
			GlStateManager.matrixMode(GL11.GL_TEXTURE);
			GlStateManager.popMatrix();
			GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		}
	}

	/** Turns what points up to {@code facing}. */
	private static void turn(final EnumFacing facing) {
		if (facing == EnumFacing.UP) {
			return;
		}
		GlStateManager.rotate(facing == EnumFacing.DOWN ? HALF : QUARTER, 1.0F, 0.0F, 0.0F);
		if (facing == EnumFacing.NORTH) {
			GlStateManager.rotate(HALF, 0.0F, 0.0F, 1.0F);
		} else if (facing == EnumFacing.WEST) {
			GlStateManager.rotate(QUARTER, 0.0F, 0.0F, 1.0F);
		} else if (facing == EnumFacing.EAST) {
			GlStateManager.rotate(-QUARTER, 0.0F, 0.0F, 1.0F);
		}
	}

	private static ResourceLocation texture(final EnumDyeColor color) {
		return new ResourceLocation(VersionExtraMod.MOD_ID, TEXTURE + (color == null ? "" : "_" + Dyes.newerName(color)) + ".png");
	}
}
