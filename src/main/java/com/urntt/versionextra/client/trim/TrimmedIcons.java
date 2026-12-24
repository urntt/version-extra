package com.urntt.versionextra.client.trim;

import com.urntt.versionextra.trim.ArmorTrim;
import com.urntt.versionextra.trim.TrimMaterial;
import com.urntt.versionextra.trim.Trimming;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Shows the trims of armor items: on their icons, where only the material counts, and in their tooltips. */
public final class TrimmedIcons {
	private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
	private static final String VARIANT = "inventory";
	private static final String HIDDEN = "HideFlags";
	/** What hid the trim before the newer game had components. */
	private static final int HIDDEN_TRIM = 128;

	/** The colors of 1.8.9 that are the most like those of the materials. */
	private static final Map<TrimMaterial, EnumChatFormatting> SIMILAR = new EnumMap<>(TrimMaterial.class);

	static {
		SIMILAR.put(TrimMaterial.QUARTZ, EnumChatFormatting.WHITE);
		SIMILAR.put(TrimMaterial.IRON, EnumChatFormatting.WHITE);
		SIMILAR.put(TrimMaterial.NETHERITE, EnumChatFormatting.DARK_GRAY);
		SIMILAR.put(TrimMaterial.REDSTONE, EnumChatFormatting.DARK_RED);
		SIMILAR.put(TrimMaterial.COPPER, EnumChatFormatting.GOLD);
		SIMILAR.put(TrimMaterial.GOLD, EnumChatFormatting.GOLD);
		SIMILAR.put(TrimMaterial.EMERALD, EnumChatFormatting.DARK_GREEN);
		SIMILAR.put(TrimMaterial.DIAMOND, EnumChatFormatting.AQUA);
		SIMILAR.put(TrimMaterial.LAPIS, EnumChatFormatting.BLUE);
		SIMILAR.put(TrimMaterial.AMETHYST, EnumChatFormatting.DARK_PURPLE);
		SIMILAR.put(TrimMaterial.RESIN, EnumChatFormatting.GOLD);
	}

	private final Map<String, TextureAtlasSprite> sprites = new HashMap<>();

	private static String colored(final ArmorTrim trim, final String key) {
		return ExactColor.of(trim.material().color(), SIMILAR.get(trim.material()), " " + StatCollector.translateToLocal(key));
	}

	@SubscribeEvent
	public void onTextures(final TextureStitchEvent.Pre event) {
		if (event.map != Minecraft.getMinecraft().getTextureMapBlocks()) {
			return;
		}
		this.sprites.clear();
		for (Item item : Item.itemRegistry) {
			if (!Trimming.isTrimmable(new ItemStack(item))) {
				continue;
			}
			ItemArmor armor = (ItemArmor) item;
			for (TrimMaterial material : TrimMaterial.values()) {
				this.sprites.computeIfAbsent(name(armor, material), name -> {
					TrimSprite sprite = new TrimSprite(picture(armor), Trimming.palette(material, armor.getArmorMaterial()));
					event.map.setTextureEntry(sprite.getIconName(), sprite);
					return sprite;
				});
			}
		}
	}

	private static String picture(final ItemArmor armor) {
		return "trims/items/" + PIECES[armor.armorType] + "_trim";
	}

	private static String name(final ItemArmor armor, final TrimMaterial material) {
		return picture(armor) + "_" + Trimming.palette(material, armor.getArmorMaterial());
	}

	@SubscribeEvent
	public void onModels(final ModelBakeEvent event) {
		for (Item item : Item.itemRegistry) {
			if (Trimming.isTrimmable(new ItemStack(item))) {
				ModelResourceLocation location = new ModelResourceLocation(Item.itemRegistry.getNameForObject(item), VARIANT);
				IBakedModel plain = event.modelRegistry.getObject(location);
				if (plain != null) {
					event.modelRegistry.putObject(location, new TrimmedModel(plain, this::sprite));
				}
			}
		}
	}

	/** What the icon of {@code stack} gets, or {@code null}. */
	private TextureAtlasSprite sprite(final ItemStack stack) {
		ArmorTrim trim = ArmorTrim.of(stack);
		return trim == null ? null : this.sprites.get(name((ItemArmor) stack.getItem(), trim.material()));
	}

	/** Below the name: that the armor has a trim, its pattern, and its material. */
	@SubscribeEvent
	public void onTooltip(final ItemTooltipEvent event) {
		ArmorTrim trim = ArmorTrim.of(event.itemStack);
		if (trim == null || (event.itemStack.getTagCompound().getInteger(HIDDEN) & HIDDEN_TRIM) != 0) {
			return;
		}
		event.toolTip.add(1, EnumChatFormatting.GRAY + StatCollector.translateToLocal("item.version-extra.smithing_template.upgrade"));
		event.toolTip.add(2, colored(trim, trim.pattern().nameKey()));
		event.toolTip.add(3, colored(trim, trim.material().nameKey()));
	}
}
