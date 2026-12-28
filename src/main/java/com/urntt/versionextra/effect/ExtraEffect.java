package com.urntt.versionextra.effect;

import com.urntt.versionextra.VersionExtraMod;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntitySilverfish;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The status effects that do something when whoever has them dies or is hurt: see {@link EffectEvents}. */
public final class ExtraEffect extends Potion {
	/** The numbers and colors of the newer release. */
	public static final ExtraEffect WIND_CHARGED = new ExtraEffect(36, "wind_charged", 12438015);
	public static final ExtraEffect WEAVING = new ExtraEffect(37, "weaving", 7891290);
	public static final ExtraEffect OOZING = new ExtraEffect(38, "oozing", 10092451);
	public static final ExtraEffect INFESTED = new ExtraEffect(39, "infested", 9214860);
	private static final List<ExtraEffect> ALL = Arrays.asList(WIND_CHARGED, WEAVING, OOZING, INFESTED);
	private static final int ICON_SIZE = 18;
	private static final int ICON_X = 6;
	private static final int ICON_Y = 7;

	/** Whether another mod draws the pictures. */
	private static boolean isDrawnElsewhere;

	private final String newerName;
	private final ResourceLocation icon;

	private ExtraEffect(final int id, final String name, final int color) {
		super(id, new ResourceLocation(name), true, color);
		this.newerName = name;
		// 1.8.9 names the potion with the effect after it too.
		this.setPotionName("potion." + VersionExtraMod.MOD_ID + "." + name);
		this.icon = new ResourceLocation(VersionExtraMod.MOD_ID, "textures/mob_effect/" + name + ".png");
	}

	/** Loads this class and so registers the effects. */
	public static void register() {
	}

	public static List<ExtraEffect> all() {
		return Collections.unmodifiableList(ALL);
	}

	/** What the newer game calls it, without its namespace. */
	public String newerName() {
		return this.newerName;
	}

	/** Its picture, 18 pixels wide. */
	public ResourceLocation icon() {
		return this.icon;
	}

	/** Leaves it to another mod to draw the pictures. */
	public static void drawElsewhere() {
		isDrawnElsewhere = true;
	}

	/** Whether {@code entity} can have {@code effect}: slimes do not ooze more, and silverfish are not infested. */
	public static boolean isPossible(final EntityLivingBase entity, final PotionEffect effect) {
		if (effect.getPotionID() == OOZING.id) {
			return !(entity instanceof EntitySlime) || entity instanceof EntityMagmaCube;
		}
		return effect.getPotionID() != INFESTED.id || !(entity instanceof EntitySilverfish);
	}

	/** Forge calls it where the game draws the pictures of its own effects from one texture. */
	@SideOnly(Side.CLIENT)
	@Override
	public void renderInventoryEffect(final int x, final int y, final PotionEffect effect, final Minecraft client) {
		if (!isDrawnElsewhere) {
			client.getTextureManager().bindTexture(this.icon);
			GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
			Gui.drawModalRectWithCustomSizedTexture(x + ICON_X, y + ICON_Y, 0.0F, 0.0F, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
		}
	}
}
