package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;

import com.urntt.versionextra.client.glide.WingsLayer;
import com.urntt.versionextra.gametest.DrawnVertices.Vertex;
import com.urntt.versionextra.glide.GlideState;
import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.glide.GlidingPlayer;
import com.urntt.versionextra.glide.WingAngles;
import com.urntt.versionextra.item.ExtraItems;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.entity.layers.LayerCape;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EnumPlayerModelParts;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Matrix4f;

/** Checks where the wings are drawn, with which textures, and how gliding players lie in the air. */
final class VersionExtraElytraLooksGameTest implements ClientGameTest {
	private static final double PRECISION = 1.0E-4;
	private static final float SCALE = 0.0625F;
	private static final int CHEST = 3;
	private static final int SNEAKING_FLAG = 1;
	private static final ResourceLocation WINGS = new ResourceLocation("version-extra", "textures/entity/equipment/wings/elytra.png");
	private static final ResourceLocation CAPE = new ResourceLocation("textures/entity/pig/pig.png");
	private static final ResourceLocation GLINT = new ResourceLocation("textures/misc/enchanted_item_glint.png");
	/** Where the newer game draws four corners of both wings, with their places on the texture. */
	private static final String STANDING = "[-0.036 1.356 0.521 0.3438 0.6875, -0.345 -0.121 0.165 0.5625 0.0625, "
			+ "-0.380 0.073 0.165 0.3750 0.0000, -0.688 1.162 0.521 0.5625 0.6875, 0.036 1.356 0.521 0.3438 0.6875, "
			+ "0.345 -0.121 0.165 0.5625 0.0625, 0.380 0.073 0.165 0.3750 0.0000, 0.688 1.162 0.521 0.5625 0.6875]";
	private static final String SNEAKING = "[-0.244 0.018 0.098 0.5625 0.0625, -0.284 0.546 0.163 0.3750 0.0000, "
			+ "-0.515 1.237 1.043 0.3438 0.6875, -1.043 0.708 0.978 0.5625 0.6875, 0.244 0.018 0.098 0.5625 0.0625, "
			+ "0.284 0.546 0.163 0.3750 0.0000, 0.515 1.237 1.043 0.3438 0.6875, 1.043 0.708 0.978 0.5625 0.6875]";
	private static final int CORNERS_OF_WINGS = 48;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(server -> TestWorld.player(server).setCurrentItemOrArmor(CHEST, new ItemStack(ExtraItems.ELYTRA)));
		context.waitFor("the elytra on the player", client -> client.thePlayer.getEquipmentInSlot(CHEST) != null);
		// The wings need some time to settle.
		context.waitTicks(60);
		checkLayers(context);
		checkModel(context);
		checkTextures(context);
		checkItems(context);
		checkBody(context);
		checkLimbs(context);
		checkSneaking(context);
		takeScreenshots(context);
		context.leaveWorld();
	}

	private static RenderPlayer renderer(final Minecraft client) {
		Render<?> any = client.getRenderManager().getEntityRenderObject(client.thePlayer);
		return (RenderPlayer) any;
	}

	private static List<WingsLayer> layers(final Render<?> renderer) {
		List<?> layers = (List<?>) Internals.get(renderer, RendererLivingEntity.class, "layerRenderers");
		return layers.stream().filter(WingsLayer.class::isInstance).map(WingsLayer.class::cast).collect(Collectors.toList());
	}

	private static void checkLayers(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			for (Render<?> renderer : client.getRenderManager().getSkinMap().values()) {
				check(layers(renderer).size() == 1, "every kind of player should have wings once");
			}
			Stream.of(new EntityZombie(client.theWorld), new EntitySkeleton(client.theWorld), new EntityArmorStand(client.theWorld)).forEach(
					wearer -> check(layers(client.getRenderManager().getEntityRenderObject(wearer)).size() == 1, wearer + " should have wings once"));
			Render<?> pig = client.getRenderManager().getEntityRenderObject(new EntityPig(client.theWorld));
			check(layers(pig).isEmpty(), "pigs should not fly");
		});
	}

	// The wings

	private static ModelBase wings(final WingsLayer layer) {
		return (ModelBase) Internals.get(layer, WingsLayer.class, "wings");
	}

	private static void checkModel(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			WingsLayer layer = layers(renderer(client)).get(0);
			String standing = corners(client.thePlayer, wings(layer));
			check(standing.equals(STANDING), "the wings should be at " + STANDING + ", not " + standing);
			WingAngles angles = ((GlidingPlayer) client.thePlayer).versionextra$glide().wings();
			Method tick = Internals.method(WingAngles.class, "tick", Vec3.class, boolean.class);
			for (int count = 0; count < 30; count++) {
				Internals.call(tick, angles, null, true);
			}
			client.thePlayer.movementInput.sneak = true;
			String sneaking = corners(client.thePlayer, wings(layer));
			client.thePlayer.movementInput.sneak = false;
			check(sneaking.equals(SNEAKING), "the wings of a sneaking player should be at " + SNEAKING + ", not " + sneaking);
			EntityZombie zombie = new EntityZombie(client.theWorld);
			zombie.setSneaking(true);
			String onZombie = corners(zombie, wings(layer));
			check(onZombie.equals(STANDING), "the wings of a zombie should be at " + STANDING + ", not " + onZombie);

			ModelBase model = wings(layer);
			model.isChild = false;
			Matrix4f adult = ModelView.of(() -> model.render(zombie, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, SCALE));
			check(ModelView.difference(adult, new Matrix4f()) < PRECISION, "drawing should leave everything in its place");
		});
	}

	/** Some of the corners of the wings, which have been built anew to see them. */
	private static String corners(final EntityLivingBase wearer, final ModelBase drawn) {
		try {
			java.lang.reflect.Constructor<?> constructor = drawn.getClass().getDeclaredConstructor();
			constructor.setAccessible(true);
			ModelBase model = (ModelBase) constructor.newInstance();
			List<String> corners = new ArrayList<>();
			model.setLivingAnimations(wearer, 0.0F, 0.0F, 1.0F);
			for (String side : new String[] {"left", "right"}) {
				ModelRenderer wing = (ModelRenderer) Internals.get(model, model.getClass(), side);
				List<Vertex> vertices = DrawnVertices.of(() -> ModelView.of(() -> wing.render(SCALE)));
				check(vertices.size() == CORNERS_OF_WINGS / 2, "a wing should be one box");
				Matrix4f place = ModelView.of(() -> wing.postRender(SCALE));
				for (Vertex vertex : vertices) {
					String texture = String.format(Locale.ROOT, "%.4f %.4f", vertex.u, vertex.v);
					if (STANDING.contains(texture)) {
						Vec3 corner = ModelView.transform(place, vertex.x, vertex.y, vertex.z);
						corners.add(String.format(Locale.ROOT, "%.3f %.3f %.3f %s", corner.xCoord, corner.yCoord, corner.zCoord, texture));
					}
				}
			}
			Collections.sort(corners);
			return corners.stream().distinct().collect(Collectors.toList()).toString();
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	/** Which texture is bound once {@code layer} was drawn: the shimmer's comes last. */
	private static boolean ends(final Minecraft client, final ResourceLocation texture, final EntityLivingBase wearer, final LayerRenderer<?> layer) {
		client.getTextureManager().bindTexture(new ResourceLocation("textures/entity/cow/cow.png"));
		draw(layer, wearer);
		return isBound(client, texture);
	}

	private static boolean isBound(final Minecraft client, final ResourceLocation texture) {
		// Only textures that were used before are known here.
		return client.getTextureManager().getTexture(texture) != null
				&& GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D) == client.getTextureManager().getTexture(texture).getGlTextureId();
	}

	@SuppressWarnings("unchecked")
	private static void draw(final LayerRenderer<?> layer, final EntityLivingBase wearer) {
		ModelView.of(() -> ((LayerRenderer<EntityLivingBase>) layer).doRenderLayer(wearer, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, SCALE));
	}

	private static void checkTextures(final ClientGameTestContext context) {
		context.waitFor("the player's own look", client -> client.thePlayer.isWearing(EnumPlayerModelParts.CAPE));
		context.runOnClient(client -> {
			AbstractClientPlayer player = client.thePlayer;
			RenderPlayer renderer = renderer(client);
			WingsLayer layer = layers(renderer).get(0);
			LayerCape cape = new LayerCape(renderer);
			client.getTextureManager().bindTexture(CAPE);
			check(ends(client, WINGS, player, layer), "the wings should have their own texture");
			// The server names the player twice at the start, and the player keeps what came first if someone has asked in between.
			Object info = Internals.call(Internals.method(AbstractClientPlayer.class, "getPlayerInfo"), player);
			Object before = Internals.get(info, NetworkPlayerInfo.class, "locationCape");
			Internals.set(info, NetworkPlayerInfo.class, "locationCape", CAPE);
			check(ends(client, CAPE, player, layer), "the wings should show the player's cape");
			check(!ends(client, CAPE, player, cape), "the cape itself should be hidden behind the wings");
			ItemStack elytra = player.getEquipmentInSlot(CHEST);
			player.setCurrentItemOrArmor(CHEST, null);
			check(ends(client, CAPE, player, cape), "without wings, the cape should be there");
			check(!ends(client, WINGS, player, layer) && !isBound(client, CAPE), "without an elytra, there should be no wings");
			player.setCurrentItemOrArmor(CHEST, elytra);
			Internals.set(info, NetworkPlayerInfo.class, "locationCape", before);

			check(!ends(client, GLINT, player, layer), "a plain elytra should not shimmer");
			ItemStack enchanted = new ItemStack(ExtraItems.ELYTRA);
			enchanted.addEnchantment(Enchantment.unbreaking, 1);
			player.setCurrentItemOrArmor(CHEST, enchanted);
			check(ends(client, GLINT, player, layer), "an enchanted one should shimmer");
			player.setCurrentItemOrArmor(CHEST, elytra);
		});
	}

	private static void checkItems(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			expectIcon(client, new ItemStack(ExtraItems.ELYTRA), "elytra");
			expectIcon(client, new ItemStack(ExtraItems.ELYTRA, 1, 430), "elytra");
			expectIcon(client, new ItemStack(ExtraItems.ELYTRA, 1, 431), "elytra_broken");
			expectIcon(client, new ItemStack(ExtraItems.TOTEM), "totem_of_undying");
		});
	}

	private static void expectIcon(final Minecraft client, final ItemStack stack, final String icon) {
		String shown = client.getRenderItem().getItemModelMesher().getItemModel(stack).getParticleTexture().getIconName();
		check(shown.equals("version-extra:item/" + icon), stack + " should look like " + icon + ", not like " + shown);
	}

	// The body

	private static void setGliding(final EntityPlayer player, final int ticks, final Vec3 movement) {
		Gliding.set(player, ticks > 0);
		GlideState state = ((GlidingPlayer) player).versionextra$glide();
		Internals.set(state, GlideState.class, "ticks", ticks);
		Internals.set(state, GlideState.class, "movement", movement);
		Internals.set(state, GlideState.class, "lastMovement", movement);
	}

	private static void checkBody(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			Vec3 south = new Vec3(0.0, 0.0, 1.0);
			expectBody(client, 0, 0.0F, south, 0.0, 0.0);
			expectBody(client, 4, 0.0F, south, -0.25 * 90.0, 0.0);
			expectBody(client, 20, 0.0F, south, -90.0, 0.0);
			expectBody(client, 20, 30.0F, south, -120.0, 0.0);
			expectBody(client, 20, -20.0F, new Vec3(1.0, -0.3, 1.0), -70.0, 45.0);
			expectBody(client, 20, 0.0F, new Vec3(-1.0, 0.0, 0.0), -90.0, -90.0);
			expectBody(client, 20, 0.0F, new Vec3(0.0, -1.0, 0.0), -90.0, 0.0);
			setGliding(client.thePlayer, 0, new Vec3(0.0, 0.0, 0.0));
			client.thePlayer.rotationPitch = 0.0F;
			client.thePlayer.prevRotationPitch = 0.0F;
		});
	}

	private static void expectBody(final Minecraft client, final int ticks, final float pitch, final Vec3 movement, final double lying, final double lean) {
		float yaw = 25.0F;
		AbstractClientPlayer player = client.thePlayer;
		player.rotationPitch = pitch;
		player.prevRotationPitch = pitch;
		player.rotationYaw = 0.0F;
		player.prevRotationYaw = 0.0F;
		player.rotationYawHead = 0.0F;
		player.prevRotationYawHead = 0.0F;
		setGliding(player, ticks, movement);
		Method rotate = Internals.method(RenderPlayer.class, "rotateCorpse", AbstractClientPlayer.class, float.class, float.class, float.class);
		Matrix4f drawn = ModelView.of(() -> Internals.call(rotate, renderer(client), player, 0.0F, yaw, 1.0F));
		Matrix4f expected = ModelView.of(() -> {
			GlStateManager.rotate(180.0F - yaw, 0.0F, 1.0F, 0.0F);
			GlStateManager.rotate((float) lying, 1.0F, 0.0F, 0.0F);
			GlStateManager.rotate((float) lean, 0.0F, 1.0F, 0.0F);
		});
		double difference = ModelView.difference(drawn, expected);
		LOGGER.info("After {} ticks, the body is {} away from its place", ticks, difference);
		check(difference < PRECISION, "after " + ticks + " ticks, the body should lie at " + lying + ", " + lean + " degrees:\n" + expected + "but does\n"
				+ drawn);
	}

	private static void checkLimbs(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			AbstractClientPlayer player = client.thePlayer;
			setGliding(player, 0, new Vec3(0.0, 0.0, 1.0));
			float[] walking = limbs(player);
			check(Math.abs(walking[0] - Math.toRadians(20.0)) < PRECISION, "the head of a standing player should look down");
			setGliding(player, 20, new Vec3(0.0, 0.0, 0.3));
			expectLimbs(player, walking, 1.0);
			// (1 / 0.2) to the third power
			setGliding(player, 20, new Vec3(0.0, 0.0, 1.0));
			expectLimbs(player, walking, 125.0);
			setGliding(player, 20, new Vec3(0.6, -0.6, 0.0));
			expectLimbs(player, walking, 46.656);
			setGliding(player, 0, new Vec3(0.0, 0.0, 0.0));
		});
	}

	private static float[] limbs(final EntityPlayer player) {
		ModelBiped model = new ModelBiped();
		model.setRotationAngles(1.0F, 1.0F, 0.0F, 0.0F, 20.0F, SCALE, player);
		return new float[] {model.bipedHead.rotateAngleX, model.bipedRightArm.rotateAngleX, model.bipedLeftArm.rotateAngleX,
				model.bipedRightLeg.rotateAngleX, model.bipedLeftLeg.rotateAngleX};
	}

	private static void expectLimbs(final EntityPlayer player, final float[] walking, final double calm) {
		float[] gliding = limbs(player);
		check(Math.abs(gliding[0] + Math.PI / 4.0) < PRECISION, "the head of a gliding player should look ahead");
		for (int limb = 1; limb < walking.length; limb++) {
			check(Math.abs(walking[limb]) > 0.1 && Math.abs(gliding[limb] - walking[limb] / calm) < PRECISION,
					"limb " + limb + " should swing by " + walking[limb] / calm + ", not " + gliding[limb]);
		}
	}

	/** Gliding players who sneak look as if they did not, but only while they are drawn. */
	private static void checkSneaking(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			client.thePlayer.movementInput.sneak = true;
			expectSneaking(client, client.thePlayer);
			client.thePlayer.movementInput.sneak = false;
			EntityOtherPlayerMP other = new EntityOtherPlayerMP(client.theWorld, client.thePlayer.getGameProfile());
			other.setSneaking(true);
			check((other.getDataWatcher().getWatchableObjectByte(0) & 1 << SNEAKING_FLAG) != 0, "the other player should sneak");
			expectSneaking(client, other);
		});
	}

	private static void expectSneaking(final Minecraft client, final AbstractClientPlayer player) {
		RenderPlayer renderer = renderer(client);
		// The game does not draw its own player from inside their head.
		Object viewer = Internals.get(client.getRenderManager(), client.getRenderManager().getClass(), "livingPlayer");
		Internals.set(client.getRenderManager(), client.getRenderManager().getClass(), "livingPlayer", player);
		for (boolean isGliding : new boolean[] {false, true}) {
			setGliding(player, isGliding ? 20 : 0, new Vec3(0.0, 0.0, 1.0));
			ModelView.of(() -> renderer.doRender(player, 0.0, 0.0, 0.0, 0.0F, 1.0F));
			check(renderer.getMainModel().isSneak == !isGliding, (isGliding ? "gliding" : "walking") + " players should be drawn "
					+ (isGliding ? "straight" : "bent"));
			check(player.isSneaking(), "the player should still sneak");
		}
		setGliding(player, 0, new Vec3(0.0, 0.0, 0.0));
		Internals.set(client.getRenderManager(), client.getRenderManager().getClass(), "livingPlayer", viewer);
	}

	private static void takeScreenshots(final ClientGameTestContext context) {
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 1);
		context.waitTicks(40);
		context.takeScreenshot("version-extra-elytra-standing");
		context.runCommand("tp @p 0.5 60 0.5 0 15");
		context.waitFor("the player to fall", client -> client.thePlayer.posY < 59.0 && client.thePlayer.posY > 20.0);
		context.holdKey(settings -> settings.keyBindJump);
		context.waitTicks(2);
		context.releaseKey(settings -> settings.keyBindJump);
		context.waitTicks(25);
		check(context.computeOnClient(client -> Gliding.isGliding(client.thePlayer)), "the player should glide");
		context.takeScreenshot("version-extra-elytra-gliding");
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 0);
		context.waitFor("the player to land", client -> client.thePlayer.onGround);
	}
}
