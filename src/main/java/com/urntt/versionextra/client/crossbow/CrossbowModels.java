package com.urntt.versionextra.client.crossbow;

import com.urntt.versionextra.client.Pose;
import com.urntt.versionextra.client.item.DrawnItem;
import com.urntt.versionextra.client.item.FrameTime;
import com.urntt.versionextra.client.item.InHandModel;
import com.urntt.versionextra.client.item.ItemModels;
import com.urntt.versionextra.client.item.NewerPlaces;
import com.urntt.versionextra.client.translated.OriginalItems;
import com.urntt.versionextra.crossbow.CrossbowLoad;
import com.urntt.versionextra.crossbow.ItemCrossbow;
import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.hand.ItemUse;
import java.util.Arrays;
import javax.vecmath.Matrix4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** How crossbows look, and where they are held ({@code items/crossbow.json} and {@code FirstPersonHandsAndItemsRenderer}). */
public final class CrossbowModels {
	/** After which part of the loading the string is further back. */
	private static final float FURTHER = 0.58F;
	private static final float SWINGING = 0.001F;
	private static final float SHAKING_POWER = 0.1F;
	private static final float SHAKING_SPEED = 1.3F;
	private static final float SHAKING = 0.004F;

	/** Where the newer game's files have it in the right hand and in the left one. */
	private static final Matrix4f FIRST_PERSON = NewerPlaces.display(-90.0F, 0.0F, -55.0F, 1.13F, 3.2F, 1.13F, 0.68F);
	private static final Matrix4f FIRST_PERSON_LEFT = NewerPlaces.display(-90.0F, 0.0F, 35.0F, 1.13F, 3.2F, 1.13F, 0.68F);
	private static final Matrix4f THIRD_PERSON = NewerPlaces.inHand(NewerPlaces.display(-90.0F, 0.0F, -60.0F, 2.0F, 0.1F, -3.0F, 0.9F));
	private static final Matrix4f THIRD_PERSON_LEFT = NewerPlaces.inHand(NewerPlaces.display(-90.0F, 0.0F, 30.0F, 2.0F, 0.1F, -3.0F, 0.9F));

	private enum Look {
		STANDBY(""),
		PULLING_0("_pulling_0"),
		PULLING_1("_pulling_1"),
		PULLING_2("_pulling_2"),
		ARROW("_arrow"),
		ROCKET("_firework");

		private final ModelResourceLocation model;

		Look(final String suffix) {
			this.model = ItemModels.of("crossbow" + suffix);
		}
	}

	public static ModelResourceLocation[] all() {
		return Arrays.stream(Look.values()).map(look -> look.model).toArray(ModelResourceLocation[]::new);
	}

	/** The model of {@code crossbow} wherever it is seen. Only the one at this computer is known to use it. */
	public static ModelResourceLocation of(final ItemStack crossbow) {
		EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
		return of(crossbow, player != null && OriginalItems.shown(ItemUse.stack(player)) == crossbow ? ItemUse.remainingTicks(player) : 0);
	}

	/** The one of someone who uses it for {@code remainingTicks} more, or not if that is 0. */
	public static ModelResourceLocation of(final ItemStack crossbow, final int remainingTicks) {
		if (CrossbowLoad.isLoaded(crossbow)) {
			return (CrossbowLoad.of(crossbow).stream().anyMatch(CrossbowLoad.Projectile::isRocket) ? Look.ROCKET : Look.ARROW).model;
		}
		if (remainingTicks <= 0) {
			return Look.STANDBY.model;
		}
		float progress = ItemCrossbow.progress(crossbow, crossbow.getMaxItemUseDuration() - remainingTicks);
		return (progress >= 1.0F ? Look.PULLING_2 : progress >= FURTHER ? Look.PULLING_1 : Look.PULLING_0).model;
	}

	@SubscribeEvent
	public void onModels(final ModelBakeEvent event) {
		for (ModelResourceLocation model : all()) {
			IBakedModel picture = event.modelRegistry.getObject(model);
			event.modelRegistry.putObject(model, new InHandModel(picture, picture, CrossbowModels::place));
		}
	}

	private static Matrix4f place(final TransformType view) {
		boolean isLeft = Hands.get().drawsLeft();
		if (view == TransformType.THIRD_PERSON) {
			return isLeft ? THIRD_PERSON_LEFT : THIRD_PERSON;
		}
		if (view != TransformType.FIRST_PERSON || !(DrawnItem.holder() instanceof EntityPlayer)) {
			return null;
		}
		Pose hand = inUse((EntityPlayer) DrawnItem.holder(), DrawnItem.stack());
		return NewerPlaces.own(hand.multiply(isLeft ? FIRST_PERSON_LEFT : FIRST_PERSON).matrix());
	}

	/** Where {@code player} moves the {@code crossbow} in the hand that is being drawn. */
	private static Pose inUse(final EntityPlayer player, final ItemStack crossbow) {
		int remainingTicks = Hands.get().drawnUseCount(player);
		if (CrossbowLoad.isLoaded(crossbow)) {
			// Only the main hand holds it in the middle, and not while the arm swings.
			return Hands.get().drawsOffhand(player) || remainingTicks <= 0 && player.getSwingProgress(FrameTime.partialTicks()) >= SWINGING ? new Pose()
					: new Pose().translate(-0.641864F, 0.0F, 0.0F).rotateY(10.0F);
		}
		if (remainingTicks <= 0) {
			return new Pose();
		}
		float held = crossbow.getMaxItemUseDuration() - (remainingTicks - FrameTime.partialTicks() + 1.0F);
		return loading(held, Math.min(held / ItemCrossbow.loadingTicks(crossbow), 1.0F));
	}

	private static Pose loading(final float held, final float power) {
		Pose pose = new Pose().translate(-0.4785682F, -0.094387F, 0.05731531F).rotateX(-11.935F).rotateY(65.3F).rotateZ(-9.785F);
		if (power > SHAKING_POWER) {
			pose.translate(0.0F, MathHelper.sin((held - SHAKING_POWER) * SHAKING_SPEED) * (power - SHAKING_POWER) * SHAKING, 0.0F);
		}
		return pose.translate(0.0F, 0.0F, power * 0.04F).scale(1.0F, 1.0F, 1.0F + power * 0.2F).rotateY(-45.0F);
	}
}
