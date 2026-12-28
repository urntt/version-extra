package com.urntt.versionextra.client.glide;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.client.translated.OriginalItems;
import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.item.ItemElytra;
import com.urntt.versionextra.mixin.client.glide.ArmorLayerAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EnumPlayerModelParts;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Draws the wings of everyone who wears an elytra ({@code WingsLayer}). */
@SideOnly(Side.CLIENT)
public final class WingsLayer implements LayerRenderer<EntityLivingBase> {
	private static final ResourceLocation TEXTURE =
			new ResourceLocation(VersionExtraMod.MOD_ID, "textures/entity/equipment/wings/elytra.png");
	/** Between the back and the wings. */
	private static final float DISTANCE = 0.125F;

	private final RendererLivingEntity<?> renderer;
	private final WingsModel wings = new WingsModel();
	/** Only for the way it draws the shimmer of enchanted armor. */
	private final ArmorLayerAccessor armor;

	private WingsLayer(final RendererLivingEntity<?> renderer) {
		this.renderer = renderer;
		this.armor = (ArmorLayerAccessor) new LayerBipedArmor(renderer);
	}

	/** Gives wings to players, armor stands, and mobs such as zombies and skeletons. */
	public static void add(final RenderManager manager) {
		manager.getSkinMap().values().forEach(WingsLayer::addTo);
		manager.entityRenderMap.values().stream().distinct().forEach(WingsLayer::addTo);
	}

	private static void addTo(final Render<?> renderer) {
		if (renderer instanceof RenderPlayer || renderer instanceof RenderBiped || renderer instanceof ArmorStandRenderer) {
			((RendererLivingEntity<?>) renderer).addLayer(new WingsLayer((RendererLivingEntity<?>) renderer));
		}
	}

	public static boolean isWorn(final EntityLivingBase wearer) {
		ItemStack stack = worn(wearer);
		return stack != null && stack.getItem() instanceof ItemElytra;
	}

	private static ItemStack worn(final EntityLivingBase wearer) {
		return OriginalItems.shown(wearer.getEquipmentInSlot(Gliding.CHEST_SLOT));
	}

	@Override
	public void doRenderLayer(final EntityLivingBase wearer, final float limbSwing, final float limbSwingAmount, final float partialTicks,
			final float age, final float headYaw, final float headPitch, final float scale) {
		if (!isWorn(wearer)) {
			return;
		}
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		Minecraft.getMinecraft().getTextureManager().bindTexture(texture(wearer));
		GlStateManager.pushMatrix();
		GlStateManager.translate(0.0F, 0.0F, DISTANCE);
		this.wings.isChild = this.renderer.getMainModel().isChild;
		this.wings.setLivingAnimations(wearer, limbSwing, limbSwingAmount, partialTicks);
		this.wings.render(wearer, limbSwing, limbSwingAmount, age, headYaw, headPitch, scale);
		if (worn(wearer).hasEffect()) {
			this.armor.versionextra$renderGlint(wearer, this.wings, limbSwing, limbSwingAmount, partialTicks, age, headYaw, headPitch, scale);
		}
		GlStateManager.popMatrix();
	}

	/** The wings show a player's cape, if there is one to see. */
	private static ResourceLocation texture(final EntityLivingBase wearer) {
		if (wearer instanceof AbstractClientPlayer) {
			AbstractClientPlayer player = (AbstractClientPlayer) wearer;
			if (player.hasPlayerInfo() && player.isWearing(EnumPlayerModelParts.CAPE) && player.getLocationCape() != null) {
				return player.getLocationCape();
			}
		}
		return TEXTURE;
	}

	@Override
	public boolean shouldCombineTextures() {
		return false;
	}
}
