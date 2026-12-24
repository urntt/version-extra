package com.urntt.versionextra.client.shield;

import com.urntt.versionextra.hand.Hands;
import java.util.Collections;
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
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.model.IPerspectiveAwareModel;
import net.minecraftforge.client.model.ISmartItemModel;
import org.apache.commons.lang3.tuple.Pair;

/** A shield as it is drawn: with one decoration, in one light, held up or not. */
final class ShieldModel implements IPerspectiveAwareModel, ISmartItemModel {
	private final Function<ItemStack, ShieldModel> models;
	private final TextureAtlasSprite particles;
	private final List<BakedQuad> quads;
	private final boolean isBlocking;
	/** The same shield in the interface, or {@code null} if this is it. */
	private final ShieldModel inGui;
	/** What a shield's glint covers. */
	private final ShieldModel glint;

	/** @param models knows the model for every stack */
	ShieldModel(final Function<ItemStack, ShieldModel> models, final TextureAtlasSprite particles, final List<BakedQuad> quads,
			final boolean isBlocking, final ShieldModel inGui, final ShieldModel glint) {
		this.models = models;
		this.particles = particles;
		this.quads = Collections.unmodifiableList(quads);
		this.isBlocking = isBlocking;
		this.inGui = inGui;
		this.glint = glint;
	}

	/** What to cover with a glint instead of this, so that it does not get stronger with each pattern. */
	IBakedModel glint() {
		return this.glint == null ? this : this.glint;
	}

	@Override
	public IBakedModel handleItemState(final ItemStack stack) {
		return this.models.apply(stack);
	}

	@Override
	public Pair<ShieldModel, Matrix4f> handlePerspective(final TransformType view) {
		return Pair.of(view == TransformType.GUI && this.inGui != null ? this.inGui : this,
				ShieldPlaces.of(view, Hands.get().drawsLeft(), this.isBlocking));
	}

	@Override
	public List<BakedQuad> getFaceQuads(final EnumFacing facing) {
		return Collections.emptyList();
	}

	@Override
	public List<BakedQuad> getGeneralQuads() {
		return this.quads;
	}

	@Override
	public boolean isAmbientOcclusion() {
		return false;
	}

	/** 1.8.9 only has one frame for these, which {@link ShieldPlaces} counts on. */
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
		return this.particles;
	}

	@SuppressWarnings("deprecation")
	@Override
	public ItemCameraTransforms getItemCameraTransforms() {
		return ItemCameraTransforms.DEFAULT;
	}

	@Override
	public VertexFormat getFormat() {
		return DefaultVertexFormats.ITEM;
	}
}
