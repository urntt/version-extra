package com.urntt.versionextra.client.trim;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.trim.ArmorTrim;
import com.urntt.versionextra.trim.Trimming;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;

/** The textures of trims on armor that someone wears. They are made when they are first seen. */
public final class WornTrims implements IResourceManagerReloadListener {
	private static final WornTrims INSTANCE = new WornTrims();
	private static final int LEGGINGS = 2;

	private final Map<String, ResourceLocation> textures = new HashMap<>();

	private WornTrims() {
	}

	public static WornTrims get() {
		return INSTANCE;
	}

	/** Forgets the textures, as other resource packs may color them in another way. */
	@Override
	public void onResourceManagerReload(final IResourceManager manager) {
		TextureManager textures = Minecraft.getMinecraft().getTextureManager();
		this.textures.values().forEach(textures::deleteTexture);
		this.textures.clear();
	}

	/** What to draw over the armor {@code stack}, or {@code null} without a trim. */
	public ResourceLocation texture(final ItemStack stack) {
		ArmorTrim trim = ArmorTrim.of(stack);
		if (trim == null || !Trimming.isTrimmable(stack)) {
			return null;
		}
		ItemArmor armor = (ItemArmor) stack.getItem();
		String name = "trims/entity/" + (armor.armorType == LEGGINGS ? "humanoid_leggings" : "humanoid") + "/" + trim.pattern().id();
		String palette = Trimming.palette(trim.material(), armor.getArmorMaterial());
		return this.textures.computeIfAbsent(name + "_" + palette, key -> create(key, name, palette));
	}

	private static ResourceLocation create(final String key, final String name, final String palette) {
		Minecraft client = Minecraft.getMinecraft();
		DynamicTexture texture;
		try {
			texture = new DynamicTexture(TrimPictures.read(client.getResourceManager(), name, palette));
		} catch (IOException e) {
			LogManager.getLogger(VersionExtraMod.MOD_ID).warn("Could not make {}", key, e);
			texture = TextureUtil.missingTexture;
		}
		ResourceLocation location = new ResourceLocation(VersionExtraMod.MOD_ID, key);
		client.getTextureManager().loadTexture(location, texture);
		return location;
	}
}
