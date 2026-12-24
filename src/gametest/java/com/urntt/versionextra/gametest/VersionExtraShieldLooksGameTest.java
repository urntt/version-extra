package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;

import com.urntt.versionextra.gametest.DrawnItems.DrawnItem;
import com.urntt.versionextra.gametest.DrawnVertices.Vertex;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.shield.ShieldBlocking;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityBanner.EnumBannerPattern;
import org.lwjgl.util.vector.Matrix4f;

/** Checks where shields are drawn, how players hold them, and that their patterns are there. */
final class VersionExtraShieldLooksGameTest implements ClientGameTest {
	private static final double PRECISION = 1.0E-4;
	private static final float SCALE = 0.0625F;
	/** A sixth of a half turn. */
	private static final float SIDEWAYS = (float) (Math.PI / 6.0);
	/** 1.8.9 swings the arms a little all the time, and not at all at this age. */
	private static final float AGE = 0.0F;
	/** The sides of the two boxes, and of the front one. */
	private static final int WHOLE = 12;
	private static final int PLATE = 6;
	private static final int CORNERS = 4;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(server -> TestWorld.player(server).inventory.setInventorySlotContents(0, new ItemStack(ExtraItems.SHIELD)));
		context.waitFor("the shield in the player's hand", client -> ShieldBlocking.isShield(client.thePlayer.getHeldItem()));
		context.waitTicks(10);
		checkInterface(context);
		checkGround(context);
		checkLayers(context);
		checkPatterns(context);
		checkHands(context, false);
		context.takeScreenshot("version-extra-shield");
		context.holdKey(settings -> settings.keyBindUseItem);
		context.waitFor("the shield to be up", client -> client.thePlayer.isUsingItem());
		context.waitTicks(10);
		checkHands(context, true);
		checkArm(context);
		takeScreenshots(context);
		context.releaseKey(settings -> settings.keyBindUseItem);
		context.waitTicks(3);
		context.leaveWorld();
	}

	// What the newer game's files say

	private static Matrix4f display(final float rotationX, final float rotationY, final float rotationZ, final float x, final float y,
			final float z, final float scale) {
		return ModelView.of(() -> {
			GlStateManager.translate(x * SCALE, y * SCALE, z * SCALE);
			GlStateManager.rotate(rotationX, 1.0F, 0.0F, 0.0F);
			GlStateManager.rotate(rotationY, 0.0F, 1.0F, 0.0F);
			GlStateManager.rotate(rotationZ, 0.0F, 0.0F, 1.0F);
			GlStateManager.scale(scale, scale, scale);
		});
	}

	private static void expectPlace(final String where, final Matrix4f drawn, final Matrix4f expected) {
		double difference = ModelView.difference(drawn, expected);
		LOGGER.info("The shield {} is {} away from its place", where, difference);
		check(difference < PRECISION, "the shield " + where + " should be drawn at\n" + expected + "but is at\n" + drawn);
	}

	private static DrawnItem only(final List<DrawnItem> items) {
		check(items.size() == 1, "one item should be drawn, not " + items.size());
		return items.get(0);
	}

	/** {@code ItemInHandRenderer.renderArmWithItem} and {@code ItemInHandLayer.submitArmWithItem}. */
	private static void checkHands(final ClientGameTestContext context, final boolean isBlocking) {
		context.runOnClient(client -> {
			Matrix4f first = only(DrawnItems.of(() -> client.getItemRenderer().renderItemInFirstPerson(1.0F))).place;
			Matrix4f arm = ModelView.of(() -> {
				// What the view does as the player looks around.
				float partialTicks = 1.0F;
				float pitch = client.thePlayer.rotationPitch - (client.thePlayer.prevRenderArmPitch
						+ (client.thePlayer.renderArmPitch - client.thePlayer.prevRenderArmPitch) * partialTicks);
				float yaw = client.thePlayer.rotationYaw - (client.thePlayer.prevRenderArmYaw
						+ (client.thePlayer.renderArmYaw - client.thePlayer.prevRenderArmYaw) * partialTicks);
				GlStateManager.rotate(pitch * 0.1F, 1.0F, 0.0F, 0.0F);
				GlStateManager.rotate(yaw * 0.1F, 0.0F, 1.0F, 0.0F);
				GlStateManager.translate(0.56F, -0.52F, -0.72F);
			});
			expectPlace("in first person" + (isBlocking ? " that blocks" : ""), first, ModelView.multiply(arm, isBlocking
					? display(0.0F, 180.0F, -5.0F, -15.0F, 3.25F, -11.0F, 1.25F) : display(0.0F, 180.0F, 5.0F, -10.0F, 1.75F, -10.0F, 1.25F)));

			Render<?> any = client.getRenderManager().getEntityRenderObject(client.thePlayer);
			RenderPlayer renderer = (RenderPlayer) any;
			ModelPlayer model = renderer.getMainModel();
			model.isChild = false;
			model.bipedRightArm.rotateAngleX = -0.4F;
			model.bipedRightArm.rotateAngleY = 0.2F;
			model.bipedRightArm.rotateAngleZ = 0.1F;
			Matrix4f third = only(DrawnItems.of(() -> new LayerHeldItem(renderer).doRenderLayer(client.thePlayer, 0.0F, 0.0F, 1.0F, 0.0F,
					0.0F, 0.0F, SCALE))).place;
			Matrix4f hand = ModelView.of(() -> {
				model.postRenderArm(SCALE);
				GlStateManager.rotate(-90.0F, 1.0F, 0.0F, 0.0F);
				GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
				GlStateManager.translate(0.0625F, 0.125F, -0.625F);
			});
			expectPlace("in third person" + (isBlocking ? " that blocks" : ""), third, ModelView.multiply(hand, isBlocking
					? display(45.0F, 155.0F, 0.0F, -3.49F, 11.0F, -2.0F, 1.0F) : display(0.0F, 90.0F, 0.0F, 10.0F, 6.0F, -4.0F, 1.0F)));
		});
	}

	private static void checkInterface(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			Matrix4f drawn = only(DrawnItems.of(() -> client.getRenderItem().renderItemIntoGUI(new ItemStack(ExtraItems.SHIELD), 20, 30))).place;
			Matrix4f slot = ModelView.of(() -> {
				GlStateManager.translate(28.0F, 38.0F, 100.0F);
				GlStateManager.scale(16.0F, -16.0F, 16.0F);
			});
			expectPlace("in the interface", drawn, ModelView.multiply(slot, display(15.0F, -25.0F, -5.0F, 2.0F, 3.0F, 0.0F, 0.65F)));
		});
	}

	/** The newer game keeps the lowest point of a dropped item one pixel above the ground when it does not bob. */
	private static void checkGround(final ClientGameTestContext context) {
		float lowest = context.computeOnClient(client -> {
			EntityItem dropped = new EntityItem(client.theWorld, 0.0, 0.0, 0.0, new ItemStack(ExtraItems.SHIELD));
			// Where the sine of its bobbing is -1.
			dropped.hoverStart = (float) (Math.PI * 1.5);
			Matrix4f place = only(DrawnItems.of(() -> client.getRenderManager().doRenderEntity(dropped, 0.0, 0.0, 0.0, 0.0F, 0.0F, true))).place;
			Matrix4f corner = ModelView.multiply(place, ModelView.of(() -> GlStateManager.translate(-0.5F, -0.5F, -0.5F)));
			// The plate reaches down for 11 pixels.
			return (float) ModelView.transform(corner, 0.0, -11.0 * SCALE, 0.0).yCoord;
		});
		LOGGER.info("The lowest point of a dropped shield is {} above the ground", lowest);
		check(Math.abs(lowest - SCALE) < PRECISION, "a dropped shield should be " + SCALE + " above the ground, not " + lowest);
	}

	/** How often each part is drawn, and in which colors. */
	private static void checkLayers(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			List<Vertex> plain = drawn(client, new ItemStack(ExtraItems.SHIELD));
			check(plain.size() == WHOLE * CORNERS, "a plain shield should have two boxes, not " + plain.size() + " vertices");
			check(plain.stream().allMatch(vertex -> isIn(client, vertex, "shield_base_nopattern")), "it should have its own texture");
			check(colors(plain).equals("[ffffff]"), "it should have the colors of its texture, not those times " + colors(plain));

			ItemStack decorated = VersionExtraShieldGameTest.decorate(EnumDyeColor.RED, "cs", "mr");
			List<Vertex> layers = drawn(client, decorated);
			check(layers.size() == (WHOLE + 3 * PLATE) * CORNERS, "three layers should lie on the shield, not "
					+ (layers.size() / CORNERS - WHOLE) / (double) PLATE);
			int first = WHOLE * CORNERS;
			int step = PLATE * CORNERS;
			check(layers.subList(0, first).stream().allMatch(vertex -> isIn(client, vertex, "shield_base")), "the wood should come first");
			expectLayer(client, layers.subList(first, first + step), "base", "[993333]");
			expectLayer(client, layers.subList(first + step, first + 2 * step), "stripe_center", "[ffffff]");
			expectLayer(client, layers.subList(first + 2 * step, first + 3 * step), "rhombus", "[ffffff]");

			decorated.addEnchantment(Enchantment.unbreaking, 1);
			int glint = drawn(client, decorated).size() - layers.size();
			check(glint == 2 * WHOLE * CORNERS, "the glint should cover the shield twice, but not its patterns: " + glint);
		});
	}

	private static void expectLayer(final Minecraft client, final List<Vertex> layer, final String texture, final String color) {
		check(layer.stream().allMatch(vertex -> isIn(client, vertex, texture)), "this layer should be " + texture);
		check(colors(layer).equals(color), texture + " should be " + color + ", not " + colors(layer));
	}

	private static List<Vertex> drawn(final Minecraft client, final ItemStack stack) {
		return DrawnVertices.of(() -> ModelView.of(() -> client.getItemRenderer().renderItem(client.thePlayer, stack,
				TransformType.THIRD_PERSON)));
	}

	private static String colors(final List<Vertex> vertices) {
		Set<String> colors = vertices.stream().map(vertex -> String.format("%06x", vertex.color)).collect(Collectors.toSet());
		return colors.toString();
	}

	private static TextureAtlasSprite sprite(final Minecraft client, final String name) {
		return client.getTextureMapBlocks().getAtlasSprite("version-extra:entity/shield/" + name);
	}

	private static boolean isIn(final Minecraft client, final Vertex vertex, final String texture) {
		TextureAtlasSprite sprite = sprite(client, texture);
		return vertex.u >= sprite.getMinU() && vertex.u <= sprite.getMaxU() && vertex.v >= sprite.getMinV() && vertex.v <= sprite.getMaxV();
	}

	/** Without the newer game's files, every pattern comes from 1.8.9's banners and only covers the front. */
	private static void checkPatterns(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			for (EnumBannerPattern pattern : EnumBannerPattern.values()) {
				TextureAtlasSprite sprite = sprite(client, pattern.getPatternName());
				check(!sprite.getIconName().equals("missingno"), "there should be a texture for " + pattern);
				int[] pixels = sprite.getFrameTextureData(0)[0];
				int size = sprite.getIconWidth();
				check(size == 64, pattern + " should have the size of the shield's texture");
				int filled = 0;
				for (int index = 0; index < pixels.length; index++) {
					boolean isInFront = index % size >= 2 && index % size < 12 && index / size >= 2 && index / size < 22;
					boolean isFilled = pixels[index] >>> 24 > 0;
					check(isInFront || !isFilled, pattern + " should not cover " + index % size + ", " + index / size);
					filled += isFilled ? 1 : 0;
				}
				check(filled > 0 && (pattern != EnumBannerPattern.BASE || filled == 200), pattern + " should be seen, but covers " + filled);
			}
		});
	}

	/** The arm that blocks follows the head, but not all the way. */
	private static void checkArm(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			expectArm(client, 0.0F, 0.0F, 0.0F, 0.0F);
			expectArm(client, 20.0F, -15.0F, 20.0F, -15.0F);
			expectArm(client, 60.0F, 70.0F, 30.0F, 25.0F);
			expectArm(client, -60.0F, -90.0F, -30.0F, -80.0F);
		});
	}

	private static void expectArm(final Minecraft client, final float yaw, final float pitch, final float followedYaw, final float followedPitch) {
		ModelBiped model = new ModelBiped();
		// What the renderer sets for a player who blocks with a sword.
		model.heldItemRight = 3;
		model.setRotationAngles(0.0F, 0.0F, AGE, yaw, pitch, SCALE, client.thePlayer);
		double x = -0.9424779 + Math.toRadians(followedPitch);
		double y = -SIDEWAYS + Math.toRadians(followedYaw);
		check(Math.abs(model.bipedRightArm.rotateAngleX - x) < PRECISION && Math.abs(model.bipedRightArm.rotateAngleY - y) < PRECISION,
				"the arm should be at " + x + ", " + y + " but is at " + model.bipedRightArm.rotateAngleX + ", " + model.bipedRightArm.rotateAngleY);
		check(model.bipedLeftArm.rotateAngleX == 0.0F, "the other arm should hang");
	}

	private static void takeScreenshots(final ClientGameTestContext context) {
		context.takeScreenshot("version-extra-shield-blocking");
		for (int view = 1; view <= 2; view++) {
			int shown = view;
			context.runOnClient(client -> client.gameSettings.thirdPersonView = shown);
			context.waitForFrames(3);
			context.takeScreenshot("version-extra-shield-blocking-" + view);
		}
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 0);
	}
}
