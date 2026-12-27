package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.HeldPlaces.display;
import static com.urntt.versionextra.gametest.HeldPlaces.only;
import static com.urntt.versionextra.gametest.TestWorld.player;

import com.urntt.versionextra.client.spyglass.SpyglassLayer;
import com.urntt.versionextra.gametest.DrawnItems.DrawnItem;
import com.urntt.versionextra.gametest.DrawnVertices.Vertex;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.spyglass.ItemSpyglass;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.particle.EntitySpellParticleFX;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.MouseHelper;
import net.minecraftforge.client.model.IPerspectiveAwareModel;
import org.lwjgl.util.vector.Matrix4f;

/** Checks spyglasses: what players see through them, and how others see players who do so. */
final class VersionExtraSpyglassGameTest implements ClientGameTest {
	private static final String WHAT = "the spyglass";
	private static final String SCOPE = "textures/misc/spyglass_scope.png";
	private static final String PUMPKIN = "textures/misc/pumpkinblur.png";
	private static final float SCALE = 0.0625F;
	private static final float PRECISION = 1.0E-4F;
	private static final int HEAD = 4;
	/** All faces of two boxes but the one where they meet. */
	private static final int FACES = 11;
	private static final int MOUSE_COUNTS = 80;
	private static final int LONGEST_USE = 1200;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraSpyglassGameTest::checkRecipe);
		context.runOnServer(server -> player(server).inventory.setInventorySlotContents(0, new ItemStack(ExtraItems.SPYGLASS)));
		context.waitFor("the spyglass in the player's hand", client -> client.thePlayer.getHeldItem() != null);
		context.waitTicks(10);
		context.runOnClient(VersionExtraSpyglassGameTest::checkModel);
		context.runOnClient(client -> {
			HeldPlaces.expectFirstPerson(client, WHAT, display(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F));
			HeldPlaces.expectThirdPerson(client, client.thePlayer, WHAT, display(0.0F, 0.0F, 0.0F, 0.0F, -2.0F, 0.0F, 1.0F));
		});
		checkSwirls(context, "XX");
		PlayedSounds.take(context);
		checkView(context, "Before", 70.0F, false);
		float speed = turn(context);

		context.holdKey(settings -> settings.keyBindUseItem);
		context.waitFor("the player to look through it", client -> client.thePlayer.isUsingItem());
		int left = context.computeOnClient(client -> client.thePlayer.getItemInUseCount());
		check(left > LONGEST_USE - 3 && left <= LONGEST_USE, "one should look through it for " + LONGEST_USE + " ticks at most, not " + left);
		context.waitTicks(30);
		context.waitForFrames(3);
		checkView(context, "Through the spyglass", 7.0F, true);
		context.takeScreenshot("version-extra-spyglass");
		float slowed = turn(context);
		LOGGER.info("{} counts of the mouse turn the player by {}, and by {} through a spyglass", MOUSE_COUNTS, speed, slowed);
		check(speed > 1.0F && Math.abs(slowed * 8.0F - speed) < 0.01F, "the mouse should turn the player an eighth as far, not " + slowed + " instead of "
				+ speed);
		checkSwirls(context, "_X");
		String heard = PlayedSounds.takeNames(context, "item.spyglass.");
		check(heard.equals("use"), "the player should hear it once, not \"" + heard + "\"");
		context.runOnClient(VersionExtraSpyglassGameTest::checkArms);
		context.runOnClient(client -> checkAtEye(client, client.thePlayer));
		checkThirdPerson(context);

		context.releaseKey(settings -> settings.keyBindUseItem);
		context.waitTicks(20);
		checkView(context, "Afterwards", 70.0F, false);
		heard = PlayedSounds.takeNames(context, "item.spyglass.");
		check(heard.equals("stop_using"), "the player should hear its end once, not \"" + heard + "\"");
		checkOther(context);
		context.leaveWorld();
	}

	private static void checkRecipe(final MinecraftServer server) {
		ItemStack ingot = new ItemStack(ExtraItems.COPPER_INGOT);
		checkMade(craft(server, null, new ItemStack(ExtraItems.AMETHYST_SHARD), null, null, ingot, null, null, ingot), ExtraItems.SPYGLASS, 1);
	}

	/** It is a picture in the interface, and two boxes in hands. */
	private static void checkModel(final Minecraft client) {
		IBakedModel model = client.getRenderItem().getItemModelMesher().getItemModel(new ItemStack(ExtraItems.SPYGLASS));
		for (TransformType view : TransformType.values()) {
			boolean isHeld = view == TransformType.FIRST_PERSON || view == TransformType.THIRD_PERSON || view == TransformType.HEAD;
			int faces = ((IPerspectiveAwareModel) model).handlePerspective(view).getLeft().getGeneralQuads().size();
			// Forge only keeps the front of a picture in the interface.
			boolean isRight = isHeld ? faces == FACES : view == TransformType.GUI ? faces == 1 : faces > 2 * FACES;
			check(isRight, "there should " + (isHeld ? "" : "not ") + "be two boxes in " + view + ", but there are " + faces + " faces");
		}
	}

	/** The field of view, the picture around it, and the hands. */
	private static void checkView(final ClientGameTestContext context, final String when, final float expectedFov, final boolean isScoping) {
		context.runOnServer(server -> player(server).setCurrentItemOrArmor(HEAD, new ItemStack(Blocks.pumpkin)));
		TestWorld.waitForAnswer(context, 2);
		context.runOnClient(client -> {
			float fov = (float) Internals.call(Internals.method(EntityRenderer.class, "getFOVModifier", float.class, boolean.class),
					client.entityRenderer, 1.0F, true);
			List<String> textures = DrawnTextures.of(() -> client.ingameGUI.renderGameOverlay(1.0F));
			int hands = DrawnItems.of(() -> client.getItemRenderer().renderItemInFirstPerson(1.0F)).size();
			LOGGER.info("{}, the field of view is {} degrees, {} items are drawn in hands, and over the view lie {}", when, fov, hands,
					textures.stream().filter(name -> name.contains("/misc/")).collect(Collectors.toList()));
			check(Math.abs(fov - expectedFov) < 0.05F, when + ", the field of view should be " + expectedFov + " degrees, not " + fov);
			check(textures.contains(SCOPE) == isScoping, when + ", there should be " + (isScoping ? "a" : "no") + " round picture");
			check(textures.contains(PUMPKIN) != isScoping, when + ", the player should " + (isScoping ? "not " : "") + "look out of the pumpkin");
			check(hands == (isScoping ? 0 : 1), when + ", " + hands + " items should not be drawn in hands");
			if (isScoping) {
				checkPicture(client);
			}
		});
		context.runOnServer(server -> player(server).setCurrentItemOrArmor(HEAD, null));
		TestWorld.waitForAnswer(context, 2);
	}

	/** The picture ends up a bit larger than the shorter side of the screen, and black is everywhere around it. */
	private static void checkPicture(final Minecraft client) {
		ScaledResolution screen = new ScaledResolution(client);
		int side = (int) (Math.min(screen.getScaledWidth(), screen.getScaledHeight()) * 1.125F);
		int left = (screen.getScaledWidth() - side) / 2;
		List<Vertex> corners = DrawnVertices.of(() -> client.ingameGUI.renderGameOverlay(1.0F));
		check(corners.stream().anyMatch(corner -> Math.abs(corner.x - left) <= 1.0F && corner.u == 0.0F && corner.v == 0.0F)
				&& corners.stream().anyMatch(corner -> Math.abs(corner.x - left - side) <= 1.0F && corner.u == 1.0F && corner.v == 1.0F),
				"the picture should be " + side + " wide");
		for (int x : new int[] {0, screen.getScaledWidth()}) {
			check(corners.stream().anyMatch(corner -> corner.x == x), "the black should reach the sides of the screen");
		}
	}

	/** How far the mouse turns the player in one frame. */
	private static float turn(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			MouseHelper own = client.mouseHelper;
			boolean hadFocus = client.inGameHasFocus;
			client.mouseHelper = new MouseHelper() {
				@Override
				public void mouseXYChange() {
					this.deltaX = MOUSE_COUNTS;
					this.deltaY = 0;
				}
			};
			float before = client.thePlayer.rotationYaw;
			WindowFocus.pretend(client, true);
			client.entityRenderer.updateCameraAndRender(1.0F, System.nanoTime());
			WindowFocus.pretend(client, false);
			client.inGameHasFocus = hadFocus;
			client.mouseHelper = own;
			float turned = client.thePlayer.rotationYaw - before;
			client.thePlayer.rotationYaw = before;
			client.thePlayer.prevRotationYaw = before;
			return turned;
		});
	}

	/** Which swirls are seen: one that is 2 blocks from the eye, and one that is 4 away. */
	private static void checkSwirls(final ClientGameTestContext context, final String expected) {
		String seen = context.computeOnClient(client -> isSeen(client, 2.0) + isSeen(client, 4.0));
		check(seen.equals(expected), "of a near and a far swirl, " + expected + " should be seen, not " + seen);
	}

	private static String isSeen(final Minecraft client, final double distance) {
		AbstractClientPlayer player = client.thePlayer;
		EntityFX swirl = new EntitySpellParticleFX.Factory().getEntityFX(0, client.theWorld, player.posX + distance, player.posY + player.getEyeHeight(),
				player.posZ, 0.0, 0.0, 0.0);
		WorldRenderer buffer = Tessellator.getInstance().getWorldRenderer();
		buffer.begin(7, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
		swirl.renderParticle(buffer, player, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F);
		boolean isSeen = buffer.getVertexCount() > 0;
		buffer.finishDrawing();
		buffer.reset();
		return isSeen ? "X" : "_";
	}

	/** {@code HumanoidModel.poseRightArm}: the arm goes with the head, and does not sway. */
	private static void checkArms(final Minecraft client) {
		expectArm(client, 0.0F, 0.0F, false, -1.9198622F);
		expectArm(client, 20.0F, 40.0F, false, -1.9198622F + 0.6981317F);
		expectArm(client, -50.0F, -70.0F, false, -2.4F);
		expectArm(client, 0.0F, 20.0F, true, -1.9198622F + 0.34906584F - 0.2617994F + 0.4F);
	}

	private static void expectArm(final Minecraft client, final float yaw, final float pitch, final boolean isSneaking, final float expected) {
		ModelBiped model = new ModelBiped();
		model.heldItemRight = 1;
		model.isSneak = isSneaking;
		// 1.8.9 sways the arms by how old their player is.
		model.setRotationAngles(0.0F, 0.0F, 13.0F, yaw, pitch, SCALE, client.thePlayer);
		float turned = (float) Math.toRadians(yaw) - 0.2617994F;
		check(Math.abs(model.bipedRightArm.rotateAngleX - expected) < PRECISION && Math.abs(model.bipedRightArm.rotateAngleY - turned) < PRECISION
				&& Math.abs(model.bipedRightArm.rotateAngleZ) < PRECISION, "the arm should be at " + expected + ", " + turned + ", 0, but is at "
				+ model.bipedRightArm.rotateAngleX + ", " + model.bipedRightArm.rotateAngleY + ", " + model.bipedRightArm.rotateAngleZ);
	}

	/** {@code PlayerItemInHandLayer.renderItemHeldToEye}: it is at the eye, and not in the hand. */
	private static void checkAtEye(final Minecraft client, final AbstractClientPlayer player) {
		RenderPlayer renderer = HeldPlaces.renderer(client, player);
		check(HeldPlaces.inHands(renderer, player).isEmpty(), "it should not be in the hand at the same time");
		checkAtEye(renderer, player, 0.3F, 0.3F);
		// It does not look up as far as the head does.
		checkAtEye(renderer, player, -1.4F, (float) (-Math.PI / 6.0));
	}

	private static void checkAtEye(final RenderPlayer renderer, final AbstractClientPlayer player, final float pitch, final float followed) {
		ModelBiped model = renderer.getMainModel();
		model.bipedHead.rotateAngleX = pitch;
		model.bipedHead.rotateAngleY = 0.5F;
		DrawnItem drawn = only(drawnByLayer(renderer, player));
		check(model.bipedHead.rotateAngleX == pitch, "the head itself should stay as it is");
		Matrix4f head = ModelView.of(() -> {
			model.bipedHead.rotateAngleX = followed;
			model.bipedHead.postRender(SCALE);
			model.bipedHead.rotateAngleX = pitch;
			GlStateManager.translate(0.0F, -0.25F, 0.0F);
			GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
			GlStateManager.scale(0.625F, -0.625F, -0.625F);
			GlStateManager.translate(2.5F / 16.0F, -0.0625F, 0.0F);
		});
		HeldPlaces.expect(WHAT + " at the eye", drawn.place, ModelView.multiply(head, display(90.0F, 0.0F, 0.0F, 0.0F, 0.0F, -16.0F, 1.6F)));
	}

	@SuppressWarnings("unchecked")
	private static List<DrawnItem> drawnByLayer(final RenderPlayer renderer, final AbstractClientPlayer player) {
		List<LayerRenderer<AbstractClientPlayer>> layers =
				(List<LayerRenderer<AbstractClientPlayer>>) Internals.get(renderer, RendererLivingEntity.class, "layerRenderers");
		List<LayerRenderer<AbstractClientPlayer>> own = layers.stream().filter(layer -> layer instanceof SpyglassLayer).collect(Collectors.toList());
		check(own.size() == 1, "there should be one layer for spyglasses, not " + own.size());
		return DrawnItems.of(() -> own.get(0).doRenderLayer(player, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, SCALE));
	}

	/** Whoever looks at themselves does not look through it. */
	private static void checkThirdPerson(final ClientGameTestContext context) {
		for (int view = 1; view <= 2; view++) {
			setView(context, view);
			context.waitTicks(15);
			context.waitForFrames(3);
			context.takeScreenshot("version-extra-spyglass-" + view);
		}
		checkView(context, "From outside", 70.0F);
		setView(context, 0);
	}

	private static void checkView(final ClientGameTestContext context, final String when, final float expectedFov) {
		context.runOnClient(client -> {
			float fov = (float) Internals.call(Internals.method(EntityRenderer.class, "getFOVModifier", float.class, boolean.class),
					client.entityRenderer, 1.0F, true);
			List<String> textures = DrawnTextures.of(() -> client.ingameGUI.renderGameOverlay(1.0F));
			check(Math.abs(fov - expectedFov) < 0.05F, when + ", the field of view should be " + expectedFov + " degrees, not " + fov);
			check(!textures.contains(SCOPE), when + ", there should be no round picture");
		});
	}

	private static void setView(final ClientGameTestContext context, final int view) {
		context.runOnClient(client -> client.gameSettings.thirdPersonView = view);
	}

	/** Another player who looks through a spyglass is heard and seen. */
	private static void checkOther(final ClientGameTestContext context) {
		int id = SecondPlayer.join(context, other -> {
			other.setPosition(2.5, TestWorld.GROUND, 3.5);
			other.inventory.mainInventory[0] = new ItemStack(ExtraItems.SPYGLASS);
		});
		PlayedSounds.take(context);
		useOther(context, id, other -> other.getHeldItem().useItemRightClick(other.worldObj, other));
		context.runOnClient(client -> {
			AbstractClientPlayer other = (AbstractClientPlayer) client.theWorld.getEntityByID(id);
			check(ItemSpyglass.isScoping(other), "the other player should be seen looking through it");
			checkAtEye(client, other);
			check(!DrawnTextures.of(() -> client.ingameGUI.renderGameOverlay(1.0F)).contains(SCOPE), "only who looks through it should have the round picture");
		});
		useOther(context, id, other -> other.stopUsingItem());
		String heard = PlayedSounds.takeNames(context, "item.spyglass.");
		check(heard.equals("use stop_using"), "the other player should be heard, but \"" + heard + "\" was");
		SecondPlayer.leave(context, id);
	}

	private static void useOther(final ClientGameTestContext context, final int id, final Consumer<EntityPlayerMP> action) {
		context.runOnServer(server -> action.accept(SecondPlayer.get(server, id)));
		TestWorld.waitForAnswer(context, 5);
	}
}
