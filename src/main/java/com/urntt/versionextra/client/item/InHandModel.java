package com.urntt.versionextra.client.item;

import java.util.List;
import java.util.function.Function;
import javax.vecmath.Matrix4f;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.model.IFlexibleBakedModel;
import net.minecraftforge.client.model.IPerspectiveAwareModel;
import org.apache.commons.lang3.tuple.Pair;

/** An item that is a flat picture, but has a shape of its own for those who hold it. */
public final class InHandModel implements IPerspectiveAwareModel {
	private final IBakedModel picture;
	private final IFlexibleBakedModel shape;
	private final Function<TransformType, Matrix4f> places;

	/** The {@code places} are where the {@code shape} is drawn, see {@link NewerPlaces}; where there is {@code null}, the {@code picture} is. */
	public InHandModel(final IBakedModel picture, final IBakedModel shape, final Function<TransformType, Matrix4f> places) {
		this.picture = picture;
		this.shape = new Shape(shape);
		this.places = places;
	}

	@Override
	public Pair<? extends IFlexibleBakedModel, Matrix4f> handlePerspective(final TransformType view) {
		Matrix4f place = this.places.apply(view);
		if (place != null) {
			return Pair.of(this.shape, place);
		}
		return this.picture instanceof IPerspectiveAwareModel ? ((IPerspectiveAwareModel) this.picture).handlePerspective(view)
				: Pair.of(this, ForgeHooksClient.getMatrix(this.picture.getItemCameraTransforms().getTransform(view)));
	}

	@Override
	public List<BakedQuad> getGeneralQuads() {
		return this.picture.getGeneralQuads();
	}

	@Override
	public List<BakedQuad> getFaceQuads(final EnumFacing side) {
		return this.picture.getFaceQuads(side);
	}

	@Override
	public boolean isAmbientOcclusion() {
		return this.picture.isAmbientOcclusion();
	}

	@Override
	public boolean isGui3d() {
		return false;
	}

	@Override
	public boolean isBuiltInRenderer() {
		return false;
	}

	@Override
	public TextureAtlasSprite getParticleTexture() {
		return this.picture.getParticleTexture();
	}

	@Override
	public ItemCameraTransforms getItemCameraTransforms() {
		return this.picture.getItemCameraTransforms();
	}

	@Override
	public VertexFormat getFormat() {
		return DefaultVertexFormats.ITEM;
	}

	/** The shape says that it is flat, too: urntt/version-forge turns those that do not around in a left hand, as 1.8.9 does with blocks. */
	private static final class Shape extends IFlexibleBakedModel.Wrapper {
		Shape(final IBakedModel shape) {
			super(shape, shape instanceof IFlexibleBakedModel ? ((IFlexibleBakedModel) shape).getFormat() : DefaultVertexFormats.ITEM);
		}

		@Override
		public boolean isGui3d() {
			return false;
		}
	}
}
