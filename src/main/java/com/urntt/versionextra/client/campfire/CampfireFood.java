package com.urntt.versionextra.client.campfire;

import com.urntt.versionextra.campfire.BlockCampfire;
import com.urntt.versionextra.campfire.TileEntityCampfire;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;

/** Draws the food that lies on a campfire ({@code CampfireRenderer}). */
public final class CampfireFood extends TileEntitySpecialRenderer<TileEntityCampfire> {
	private static final float SIZE = 0.375F;
	private static final double HEIGHT = 0.44921875;
	private static final float QUARTER = 90.0F;
	private static final float HALF = 180.0F;

	@Override
	public void renderTileEntityAt(final TileEntityCampfire campfire, final double x, final double y, final double z, final float partialTicks,
			final int destroyStage) {
		IBlockState state = campfire.getWorld().getBlockState(campfire.getPos());
		if (!(state.getBlock() instanceof BlockCampfire)) {
			return;
		}
		RenderItem renderer = Minecraft.getMinecraft().getRenderItem();
		for (int place = 0; place < TileEntityCampfire.PLACES; place++) {
			ItemStack food = campfire.food(place);
			if (food == null) {
				continue;
			}
			EnumFacing side = TileEntityCampfire.sideOf(place, state.getValue(BlockCampfire.FACING));
			GlStateManager.pushMatrix();
			GlStateManager.translate(x + 0.5, y + HEIGHT, z + 0.5);
			GlStateManager.rotate(-side.getHorizontalIndex() * QUARTER, 0.0F, 1.0F, 0.0F);
			GlStateManager.rotate(QUARTER, 1.0F, 0.0F, 0.0F);
			GlStateManager.translate(-TileEntityCampfire.DISTANCE, -TileEntityCampfire.DISTANCE, 0.0);
			GlStateManager.scale(SIZE, SIZE, SIZE);
			// As in item frames, 1.8.9's flat items show their back.
			if (!renderer.shouldRenderItemIn3D(food)) {
				GlStateManager.rotate(HALF, 0.0F, 1.0F, 0.0F);
			}
			renderer.renderItem(food, ItemCameraTransforms.TransformType.FIXED);
			GlStateManager.popMatrix();
		}
	}
}
