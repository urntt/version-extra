package com.urntt.versionextra.client.arrow;

import com.urntt.versionextra.VersionExtraMod;
import net.minecraft.client.renderer.entity.RenderArrow;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.ResourceLocation;

/** Draws spectral arrows, which only differ from others in their texture. */
public final class SpectralArrowRenderer extends RenderArrow {
	private static final ResourceLocation TEXTURE =
			new ResourceLocation(VersionExtraMod.MOD_ID, "textures/entity/projectiles/arrow_spectral.png");

	public SpectralArrowRenderer(final RenderManager manager) {
		super(manager);
	}

	@Override
	protected ResourceLocation getEntityTexture(final EntityArrow arrow) {
		return TEXTURE;
	}
}
