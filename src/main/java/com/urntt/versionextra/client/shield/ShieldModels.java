package com.urntt.versionextra.client.shield;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.client.item.ItemModels;
import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.shield.ShieldDecoration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javax.vecmath.Vector3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntityBanner.EnumBannerPattern;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Makes the models of shields, one for each decoration that is seen. */
public final class ShieldModels {
	private static final ResourceLocation PLAIN = new ResourceLocation(VersionExtraMod.MOD_ID, "entity/shield/shield_base_nopattern");
	private static final ResourceLocation DECORATED = new ResourceLocation(VersionExtraMod.MOD_ID, "entity/shield/shield_base");
	private static final String PATTERNS = "entity/shield/";
	/** The splinters of a broken shield. */
	private static final String PARTICLES = "minecraft:blocks/planks_big_oak";
	private static final int MOST_PATTERNS = 16;
	private static final int MOST_MODELS = 256;

	/** Whether the shield that is being drawn is held up. */
	private static boolean isBlocking;

	private final Map<EnumBannerPattern, TextureAtlasSprite> patterns = new EnumMap<>(EnumBannerPattern.class);
	private final Cache<String, ShieldModel> models = CacheBuilder.newBuilder().maximumSize(MOST_MODELS).build();
	private TextureMap textures;

	/** Called before {@code holder}'s item is drawn. */
	public static void startHolder(final EntityLivingBase holder) {
		isBlocking = holder instanceof EntityPlayer && Hands.get().drawnUseCount((EntityPlayer) holder) > 0;
	}

	public static void endHolder() {
		isBlocking = false;
	}

	/** What a glint is drawn on for an item that is drawn as {@code model}. */
	public static IBakedModel glint(final IBakedModel model) {
		return model instanceof ShieldModel ? ((ShieldModel) model).glint() : model;
	}

	@SubscribeEvent
	public void onTextures(final TextureStitchEvent.Pre event) {
		if (event.map != Minecraft.getMinecraft().getTextureMapBlocks()) {
			return;
		}
		event.map.registerSprite(PLAIN);
		event.map.registerSprite(DECORATED);
		for (EnumBannerPattern pattern : EnumBannerPattern.values()) {
			PatternSprite sprite = new PatternSprite(new ResourceLocation(VersionExtraMod.MOD_ID, PATTERNS + pattern.getPatternName()), pattern);
			event.map.setTextureEntry(sprite.getIconName(), sprite);
			this.patterns.put(pattern, sprite);
		}
	}

	@SubscribeEvent
	public void onModels(final ModelBakeEvent event) {
		this.textures = Minecraft.getMinecraft().getTextureMapBlocks();
		this.models.invalidateAll();
		event.modelRegistry.putObject(ItemModels.of("shield"),
				this.make(null, new NBTTagList(), false));
	}

	private ShieldModel of(final ItemStack stack) {
		EnumDyeColor color = ShieldDecoration.color(stack);
		NBTTagList layers = ShieldDecoration.patterns(stack);
		boolean blocking = isBlocking;
		String key = color + " " + blocking + " " + layers;
		ShieldModel model = this.models.getIfPresent(key);
		if (model == null) {
			model = this.make(color, layers, blocking);
			this.models.put(key, model);
		}
		return model;
	}

	private ShieldModel make(final EnumDyeColor color, final NBTTagList layers, final boolean blocking) {
		boolean isDecorated = color != null || !layers.hasNoTags();
		TextureAtlasSprite base = this.textures.getAtlasSprite((isDecorated ? DECORATED : PLAIN).toString());
		TextureAtlasSprite particles = this.textures.getAtlasSprite(PARTICLES);
		List<BakedQuad> whole = ShieldShape.whole(base);
		ShieldModel glint = new ShieldModel(this::of, particles, whole, blocking, null, null);
		if (!isDecorated) {
			ShieldModel inGui = new ShieldModel(this::of, particles, ShieldShape.whole(base, ShieldPlaces.guiLight()), blocking, null, glint);
			return new ShieldModel(this::of, particles, whole, blocking, inGui, glint);
		}
		EnumDyeColor ground = color == null ? EnumDyeColor.WHITE : color;
		ShieldModel inGui = new ShieldModel(this::of, particles, this.decorate(base, ground, layers, ShieldPlaces.guiLight()), blocking, null, glint);
		return new ShieldModel(this::of, particles, this.decorate(base, ground, layers, normal -> 1.0F), blocking, inGui, glint);
	}

	/** The shield, on it the color of the banner, and on that the patterns ({@code BannerRenderer.submitPatterns}). */
	private List<BakedQuad> decorate(final TextureAtlasSprite base, final EnumDyeColor ground, final NBTTagList layers,
			final Function<Vector3f, Float> light) {
		List<BakedQuad> quads = new ArrayList<>(ShieldShape.whole(base, light));
		quads.addAll(ShieldShape.plate(this.patterns.get(EnumBannerPattern.BASE), light, rgb(ground)));
		for (int index = 0; index < layers.tagCount() && index < MOST_PATTERNS; index++) {
			NBTTagCompound layer = layers.getCompoundTagAt(index);
			EnumBannerPattern pattern = EnumBannerPattern.getPatternByID(layer.getString("Pattern"));
			if (pattern != null) {
				quads.addAll(ShieldShape.plate(this.patterns.get(pattern), light, rgb(EnumDyeColor.byDyeDamage(layer.getInteger("Color")))));
			}
		}
		return quads;
	}

	/** The colors of 1.8.9's banners. */
	private static int rgb(final EnumDyeColor color) {
		return color.getMapColor().colorValue;
	}
}
