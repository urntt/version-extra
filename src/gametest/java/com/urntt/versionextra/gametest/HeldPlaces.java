package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;

import com.urntt.versionextra.gametest.DrawnItems.DrawnItem;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import org.lwjgl.util.vector.Matrix4f;

/** Where the newer game holds items ({@code ItemInHandRenderer.renderArmWithItem}, {@code ItemInHandLayer.submitArmWithItem}). */
final class HeldPlaces {
	private static final double PRECISION = 1.0E-4;
	private static final float SCALE = 0.0625F;

	private HeldPlaces() {
	}

	/** What a file of the newer game says. */
	static Matrix4f display(final float rotationX, final float rotationY, final float rotationZ, final float x, final float y,
			final float z, final float scale) {
		return ModelView.of(() -> {
			GlStateManager.translate(x * SCALE, y * SCALE, z * SCALE);
			GlStateManager.rotate(rotationX, 1.0F, 0.0F, 0.0F);
			GlStateManager.rotate(rotationY, 0.0F, 1.0F, 0.0F);
			GlStateManager.rotate(rotationZ, 0.0F, 0.0F, 1.0F);
			GlStateManager.scale(scale, scale, scale);
		});
	}

	static void expect(final String what, final Matrix4f drawn, final Matrix4f expected) {
		double difference = ModelView.difference(drawn, expected);
		LOGGER.info("{} is {} away from its place", what, difference);
		check(difference < PRECISION, what + " should be drawn at\n" + expected + "but is at\n" + drawn);
	}

	static DrawnItem only(final List<DrawnItem> items) {
		check(items.size() == 1, "one item should be drawn, not " + items.size());
		return items.get(0);
	}

	/** Compares where the player's item is in their own view with the place {@code display} there. */
	static void expectFirstPerson(final Minecraft client, final String what, final Matrix4f display) {
		expect(what + " in first person", firstPerson(client), display);
	}

	/** Where the player's item is in their own view, seen from where the newer game places it. */
	static Matrix4f firstPerson(final Minecraft client) {
		return firstPerson(client, false);
	}

	/** The same for the only item, which may also be in the left hand. */
	static Matrix4f firstPerson(final Minecraft client, final boolean isLeft) {
		Matrix4f drawn = only(DrawnItems.of(() -> client.getItemRenderer().renderItemInFirstPerson(1.0F))).place;
		Matrix4f arm = ModelView.of(() -> {
			// What the view does as the player looks around.
			float partialTicks = 1.0F;
			float pitch = client.thePlayer.rotationPitch - (client.thePlayer.prevRenderArmPitch
					+ (client.thePlayer.renderArmPitch - client.thePlayer.prevRenderArmPitch) * partialTicks);
			float yaw = client.thePlayer.rotationYaw - (client.thePlayer.prevRenderArmYaw
					+ (client.thePlayer.renderArmYaw - client.thePlayer.prevRenderArmYaw) * partialTicks);
			GlStateManager.rotate(pitch * 0.1F, 1.0F, 0.0F, 0.0F);
			GlStateManager.rotate(yaw * 0.1F, 0.0F, 1.0F, 0.0F);
			GlStateManager.translate(isLeft ? -0.56F : 0.56F, -0.52F, -0.72F);
		});
		return ModelView.multiply(ModelView.undo(arm), drawn);
	}

	/** Compares where the item in {@code player}'s right hand is for others with the place {@code display} there. */
	static void expectThirdPerson(final Minecraft client, final AbstractClientPlayer player, final String what, final Matrix4f display) {
		expect(what + " in third person", thirdPerson(client, player), display);
	}

	/** Where the item in {@code player}'s right hand is for others, seen from where the newer game places it. */
	static Matrix4f thirdPerson(final Minecraft client, final AbstractClientPlayer player) {
		return thirdPerson(client, player, false);
	}

	/** The same for the only item, which may also be in the left hand. */
	static Matrix4f thirdPerson(final Minecraft client, final AbstractClientPlayer player, final boolean isLeft) {
		RenderPlayer renderer = renderer(client, player);
		ModelPlayer model = renderer.getMainModel();
		model.isChild = false;
		turn(isLeft ? model.bipedLeftArm : model.bipedRightArm, -0.4F, 0.2F, 0.1F);
		Matrix4f drawn = only(inHands(renderer, player)).place;
		float side = isLeft ? -1.0F : 1.0F;
		// The left arm is the right one in a mirror; the model knows how thin it is.
		turn(model.bipedRightArm, -0.4F, side * 0.2F, side * 0.1F);
		Matrix4f hand = ModelView.of(() -> {
			GlStateManager.scale(side, 1.0F, 1.0F);
			model.postRenderArm(SCALE);
			GlStateManager.rotate(-90.0F, 1.0F, 0.0F, 0.0F);
			GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
			GlStateManager.translate(0.0625F, 0.125F, -0.625F);
			GlStateManager.scale(side, 1.0F, 1.0F);
		});
		return ModelView.multiply(ModelView.undo(hand), drawn);
	}

	private static void turn(final ModelRenderer arm, final float x, final float y, final float z) {
		arm.rotateAngleX = x;
		arm.rotateAngleY = y;
		arm.rotateAngleZ = z;
	}

	static RenderPlayer renderer(final Minecraft client, final AbstractClientPlayer player) {
		Render<?> any = client.getRenderManager().getEntityRenderObject(player);
		return (RenderPlayer) any;
	}

	/** What others see in the hands of {@code player}. */
	static List<DrawnItem> inHands(final RenderPlayer renderer, final AbstractClientPlayer player) {
		return DrawnItems.of(() -> new LayerHeldItem(renderer).doRenderLayer(player, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, SCALE));
	}
}
