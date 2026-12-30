package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.player;

import com.urntt.versionextra.cooldown.Cooldowns;
import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.item.ExtraItems;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.fml.common.Loader;

/** Checks what the content gains from urntt/version-forge, if that mod is there too: its offhand, and its poses. */
final class VersionExtraBothModsGameTest implements ClientGameTest {
	private static final String PACKAGE = "com.urntt.version.";
	static final String NEWER = "V26_4_1";
	static final String OLDER = "V1_8_9";
	private static final int RAISED_TICKS = 5;
	private static final int DURABILITY = 336;
	private static final float HIT = 10.0F;
	private static final double HIGH = 60.0;
	private static final float SCALE = 0.0625F;
	/** How far {@code HumanoidModel.poseBlockingArm} raises an arm. */
	private static final float RAISED = -0.9424779F;
	private static final int CHEST = 3;

	@Override
	public void run(final ClientGameTestContext context) {
		if (!Loader.isModLoaded("version")) {
			LOGGER.info("urntt/version-forge is not here, so there is nothing to check with it");
			return;
		}
		context.createWorld();
		TestWorld.moveToOrigin(context);
		check(!context.computeOnClient(client -> Hands.get().hasOffhand(client.thePlayer)), "there should be no offhand at first");
		choose(context, "OFFHAND", NEWER);
		TestWorld.waitForAnswer(context, 3);
		check(context.computeOnClient(client -> Hands.get().hasOffhand(client.thePlayer))
				&& context.computeOnServer(server -> Hands.get().hasOffhand(player(server))), "both sides should know of the offhand");
		checkShield(context);
		checkOrder(context);
		checkAxe(context);
		checkBreaking(context);
		checkTotem(context);
		checkPoses(context);
		context.leaveWorld();
	}

	/** Chooses the version of a feature of the other mod, which this one is built without. */
	static void choose(final ClientGameTestContext context, final String feature, final String version) {
		context.runOnClient(client -> {
			try {
				Class<?> features = Class.forName(PACKAGE + "feature.Features");
				Class<?> versions = Class.forName(PACKAGE + "feature.GameVersion");
				Object config = Class.forName(PACKAGE + "client.ClientProxy").getMethod("config").invoke(null);
				Class<?> kind = Class.forName(PACKAGE + "feature.Feature");
				config.getClass().getMethod("setVersion", kind, versions).invoke(config, features.getField(feature).get(null),
						versions.getField(version).get(null));
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
	}

	/** Chooses the version of all features of the other mod, if it is there. */
	static void chooseAll(final ClientGameTestContext context, final String version) {
		if (!Loader.isModLoaded("version")) {
			return;
		}
		context.runOnClient(client -> {
			try {
				Class<?> versions = Class.forName(PACKAGE + "feature.GameVersion");
				Object config = Class.forName(PACKAGE + "client.ClientProxy").getMethod("config").invoke(null);
				config.getClass().getMethod("applyPreset", versions).invoke(config, versions.getField(version).get(null));
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
	}

	/** The names of the sounds that the other mod shows. */
	private static String subtitles(final Minecraft client) {
		try {
			Class<?> proxy = Class.forName(PACKAGE + "client.ClientProxy");
			Class<?> type = Class.forName(PACKAGE + "client.sound.Subtitles");
			StringBuilder texts = new StringBuilder();
			for (Object subtitle : (List<?>) Internals.get(proxy.getMethod("subtitles").invoke(null), type, "subtitles")) {
				texts.append(Internals.call(Internals.method(subtitle.getClass(), "text"), subtitle)).append('\n');
			}
			return texts.toString();
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	/** Sets an option of the other mod. */
	static void setOption(final ClientGameTestContext context, final String option, final int value) {
		context.runOnClient(client -> {
			try {
				Class<?> options = Class.forName(PACKAGE + "client.option.NewerOption");
				Object config = Class.forName(PACKAGE + "client.ClientProxy").getMethod("config").invoke(null);
				config.getClass().getMethod("setOption", options, int.class).invoke(config, options.getField(option).get(null), value);
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
	}

	static void hold(final ClientGameTestContext context, final ItemStack main, final ItemStack offhand) {
		context.releaseKey(settings -> settings.keyBindUseItem);
		TestWorld.waitForAnswer(context, 3);
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			player.inventory.currentItem = 0;
			player.inventory.setInventorySlotContents(0, main);
			Hands.get().setOffhand(player, offhand);
			player.setHealth(player.getMaxHealth());
			player.getFoodStats().setFoodLevel(10);
		});
		context.waitFor("the items in the player's hands", client -> ItemStack.areItemStacksEqual(client.thePlayer.getHeldItem(), main)
				&& ItemStack.areItemStacksEqual(Hands.get().offhand(client.thePlayer), offhand));
		TestWorld.waitForAnswer(context, 2);
	}

	private static void use(final ClientGameTestContext context) {
		context.holdKey(settings -> settings.keyBindUseItem);
		context.waitFor("the player to use something", client -> client.thePlayer.isUsingItem());
		context.waitTicks(RAISED_TICKS + 2);
		TestWorld.waitForAnswer(context, 2);
	}

	/** How much health a zombie with {@code weapon} takes that stands in front of the player, or behind. */
	private static float hit(final ClientGameTestContext context, final boolean isInFront, final ItemStack weapon) {
		float hurt = context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			EntityZombie zombie = new EntityZombie(player.worldObj);
			zombie.setPosition(player.posX, player.posY, player.posZ + (isInFront ? 2.0 : -2.0));
			zombie.setCurrentItemOrArmor(0, weapon);
			player.hurtResistantTime = 0;
			float before = player.getHealth();
			player.attackEntityFrom(DamageSource.causeMobDamage(zombie), HIT);
			return before - player.getHealth();
		});
		TestWorld.waitForAnswer(context, 3);
		return hurt;
	}

	private static void checkShield(final ClientGameTestContext context) {
		setOption(context, "SUBTITLES", 1);
		hold(context, new ItemStack(Items.stick), new ItemStack(ExtraItems.SHIELD));
		use(context);
		context.runOnClient(client -> {
			EntityPlayer player = client.thePlayer;
			check(player.getItemInUse().getItem() == ExtraItems.SHIELD && Hands.get().usesOffhand(player), "the offhand's shield should be up");
			ModelPlayer model = new ModelPlayer(0.0F, false);
			model.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, SCALE, player);
			LOGGER.info("The arms with a shield in the left hand: {} and {}", model.bipedLeftArm.rotateAngleX, model.bipedRightArm.rotateAngleX);
			check(Math.abs(model.bipedLeftArm.rotateAngleX - RAISED) < 0.1F && Math.abs(model.bipedRightArm.rotateAngleX) < 0.4F,
					"only the left arm should be raised");
		});
		check(hit(context, true, null) == 0.0F, "a shield in the offhand should block");
		check(context.computeOnClient(VersionExtraBothModsGameTest::subtitles).contains("Shield takes a hit"), "the block should have a subtitle");
		check(hit(context, false, null) == HIT, "but not from behind");
		int worn = context.computeOnServer(server -> Hands.get().offhand(player(server)).getItemDamage());
		check(worn == 1 + (int) HIT, "the shield should wear by " + (1 + (int) HIT) + ", not " + worn);
		check(context.computeOnClient(client -> client.thePlayer.isUsingItem()), "and stay up");
		context.takeScreenshot("version-extra-shield-offhand");
		setOption(context, "SUBTITLES", 0);
	}

	/** The main hand's item is used first, but a sword leaves blocking to a shield. */
	private static void checkOrder(final ClientGameTestContext context) {
		hold(context, new ItemStack(ExtraItems.SHIELD), new ItemStack(Items.apple));
		use(context);
		check(context.computeOnClient(client -> client.thePlayer.getItemInUse().getItem() == ExtraItems.SHIELD),
				"the main hand's shield should be used before an apple in the offhand");
		check(hit(context, true, null) == 0.0F, "and block");
		hold(context, new ItemStack(Items.iron_sword), new ItemStack(ExtraItems.SHIELD));
		use(context);
		check(context.computeOnClient(client -> client.thePlayer.getItemInUse().getItem() == ExtraItems.SHIELD),
				"the offhand's shield should be used instead of a sword");
		check(hit(context, true, null) == 0.0F, "and block too");
	}

	private static void checkAxe(final ClientGameTestContext context) {
		hold(context, new ItemStack(Items.stick), new ItemStack(ExtraItems.SHIELD));
		use(context);
		check(hit(context, true, new ItemStack(Items.iron_axe)) == 0.0F, "the shield should block an axe");
		check(context.computeOnClient(client -> !client.thePlayer.isUsingItem() && Cooldowns.isActive(client.thePlayer, ExtraItems.SHIELD)),
				"but be down then");
		context.runOnServer(server -> Cooldowns.start(player(server), ExtraItems.SHIELD, 1));
		context.waitFor("the end of the cooldown", client -> !Cooldowns.isActive(client.thePlayer, ExtraItems.SHIELD));
	}

	private static void checkBreaking(final ClientGameTestContext context) {
		hold(context, new ItemStack(Items.stick), new ItemStack(ExtraItems.SHIELD, 1, DURABILITY - 3));
		use(context);
		check(hit(context, true, null) == 0.0F, "the shield should block the hit that breaks it");
		check(context.computeOnServer(server -> Hands.get().offhand(player(server)) == null && player(server).getHeldItem() != null),
				"the shield should be gone, and nothing else");
		context.waitFor("the empty offhand", client -> Hands.get().offhand(client.thePlayer) == null);
		context.releaseKey(settings -> settings.keyBindUseItem);
	}

	private static void checkTotem(final ClientGameTestContext context) {
		hold(context, new ItemStack(ExtraItems.TOTEM), new ItemStack(ExtraItems.TOTEM));
		for (boolean isMain : new boolean[] {true, false}) {
			context.runOnServer(server -> {
				EntityPlayerMP player = player(server);
				player.hurtResistantTime = 0;
				player.setAbsorptionAmount(0.0F);
				player.attackEntityFrom(DamageSource.generic, 1000.0F);
				check(player.isEntityAlive() && player.getHeldItem() == null, "a totem should save the player, the main hand's first");
				check((Hands.get().offhand(player) != null) == isMain, "then the offhand's");
			});
		}
		context.runOnServer(server -> {
			player(server).clearActivePotions();
			player(server).setAbsorptionAmount(0.0F);
			player(server).setHealth(player(server).getMaxHealth());
		});
	}

	/** A gliding player is low, and gets the pose that the other mod says once they landed. */
	private static void checkPoses(final ClientGameTestContext context) {
		choose(context, "SNEAK_EYE", NEWER);
		choose(context, "SNEAK_BOX", NEWER);
		choose(context, "POSES", NEWER);
		context.runOnServer(server -> player(server).setCurrentItemOrArmor(CHEST, new ItemStack(ExtraItems.ELYTRA)));
		context.runCommand("tp @p 0.5 " + HIGH + " 0.5 0 0");
		context.waitFor("the player to fall", client -> client.thePlayer.posY > HIGH - 20.0 && client.thePlayer.posY < HIGH - 1.0
				&& !client.thePlayer.onGround && Gliding.chest(client.thePlayer) != null);
		context.holdKey(settings -> settings.keyBindJump);
		context.waitFor("the player to glide", client -> Gliding.isGliding(client.thePlayer));
		context.releaseKey(settings -> settings.keyBindJump);
		TestWorld.waitForAnswer(context, 3);
		expectBody(context, 0.6F, 0.4F);
		context.holdKey(settings -> settings.keyBindSneak);
		TestWorld.waitForAnswer(context, 3);
		expectBody(context, 0.6F, 0.4F);
		context.runCommand("tp @p 0.5 " + TestWorld.GROUND + " 0.5 0 0");
		context.waitFor("the player to land", client -> client.thePlayer.onGround && !Gliding.isGliding(client.thePlayer));
		TestWorld.waitForAnswer(context, 3);
		expectBody(context, 1.5F, 1.27F);
		context.releaseKey(settings -> settings.keyBindSneak);
		TestWorld.waitForAnswer(context, 3);
		expectBody(context, 1.8F, 1.62F);
		for (String feature : new String[] {"SNEAK_EYE", "SNEAK_BOX", "POSES", "OFFHAND"}) {
			choose(context, feature, OLDER);
		}
	}

	private static void expectBody(final ClientGameTestContext context, final float height, final float eyes) {
		float[] own = context.computeOnClient(client -> new float[] {client.thePlayer.height, client.thePlayer.getEyeHeight()});
		float[] server = context.computeOnServer(running -> new float[] {player(running).height, player(running).getEyeHeight()});
		LOGGER.info("The player is {} high with the eyes at {}, and {} and {} on the server", own[0], own[1], server[0], server[1]);
		check(own[0] == height && Math.abs(own[1] - eyes) < 1.0E-4F, "the player should be " + height + " high with the eyes at " + eyes);
		check(server[0] == height && Math.abs(server[1] - eyes) < 1.0E-4F, "and the server should agree");
	}
}
