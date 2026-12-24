package com.urntt.versionextra.client.trim;

import com.google.common.base.Function;
import com.google.common.base.Optional;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.vecmath.Matrix4f;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.model.IFlexibleBakedModel;
import net.minecraftforge.client.model.IPerspectiveAwareModel;
import net.minecraftforge.client.model.ISmartItemModel;
import net.minecraftforge.client.model.ItemLayerModel;
import org.apache.commons.lang3.tuple.Pair;

/** The model of a piece of armor, which gets one more layer if the item has a trim. */
final class TrimmedModel implements IPerspectiveAwareModel, ISmartItemModel {
	/** The number of a color that no item has. */
	private static final int UNTINTED = 15;

	private final IBakedModel plain;
	private final Function<ItemStack, TextureAtlasSprite> sprites;
	private final List<BakedQuad> quads;
	private final Map<String, TrimmedModel> trimmed = new HashMap<>();

	/** The {@code sprites} are the trims of items, or {@code null}. */
	TrimmedModel(final IBakedModel plain, final Function<ItemStack, TextureAtlasSprite> sprites) {
		this(plain, sprites, plain.getGeneralQuads());
	}

	private TrimmedModel(final IBakedModel plain, final Function<ItemStack, TextureAtlasSprite> sprites, final List<BakedQuad> quads) {
		this.plain = plain;
		this.sprites = sprites;
		this.quads = quads;
	}

	@Override
	public IBakedModel handleItemState(final ItemStack stack) {
		TextureAtlasSprite sprite = this.sprites.apply(stack);
		return sprite == null ? this : this.trimmed.computeIfAbsent(sprite.getIconName(), name -> {
			List<BakedQuad> layers = new ArrayList<>(this.quads);
			layers.addAll(ItemLayerModel.instance.getQuadsForSprite(UNTINTED, sprite, DefaultVertexFormats.ITEM, Optional.absent()));
			return new TrimmedModel(this.plain, this.sprites, layers);
		});
	}

	@Override
	public List<BakedQuad> getGeneralQuads() {
		return this.quads;
	}

	@Override
	public List<BakedQuad> getFaceQuads(final EnumFacing side) {
		return this.plain.getFaceQuads(side);
	}

	@Override
	public Pair<? extends IFlexibleBakedModel, Matrix4f> handlePerspective(final ItemCameraTransforms.TransformType place) {
		return Pair.of(this, this.plain instanceof IPerspectiveAwareModel ? ((IPerspectiveAwareModel) this.plain).handlePerspective(place).getRight()
				: ForgeHooksClient.getMatrix(this.plain.getItemCameraTransforms().getTransform(place)));
	}

	@Override
	public boolean isAmbientOcclusion() {
		return this.plain.isAmbientOcclusion();
	}

	@Override
	public boolean isGui3d() {
		return this.plain.isGui3d();
	}

	@Override
	public boolean isBuiltInRenderer() {
		return this.plain.isBuiltInRenderer();
	}

	@Override
	public TextureAtlasSprite getParticleTexture() {
		return this.plain.getParticleTexture();
	}

	@Override
	public ItemCameraTransforms getItemCameraTransforms() {
		return this.plain.getItemCameraTransforms();
	}

	@Override
	public VertexFormat getFormat() {
		return DefaultVertexFormats.ITEM;
	}
}
