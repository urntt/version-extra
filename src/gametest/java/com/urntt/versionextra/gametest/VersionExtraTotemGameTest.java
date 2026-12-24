package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.client.totem.TotemAnimation;
import com.urntt.versionextra.gametest.DrawnItems.DrawnItem;
import com.urntt.versionextra.item.ExtraItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import org.lwjgl.util.vector.Matrix4f;

/** Checks whom a totem of undying saves, and what is seen and heard of it. */
final class VersionExtraTotemGameTest implements ClientGameTest {
	private static final double PRECISION = 1.0E-4;
	private static final float DEADLY = 1000.0F;
	private static final int SHOWN_TICKS = 40;
	private static final int EMITTING_TICKS = 30;
	private static final int SHORTEST_LIFE = 60;
	private static final int LONGEST_LIFE = 71;
	private static final int FIRST_ICON = 160;
	private static final int LAST_ICON = 167;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		checkSaving(context);
		checkMobs(context);
		checkSparks(context);
		checkOwn(context);
		checkOthers(context);
		context.leaveWorld();
	}

	private static void hold(final EntityPlayerMP player, final ItemStack stack) {
		player.inventory.currentItem = 0;
		player.inventory.setInventorySlotContents(0, stack);
		player.hurtResistantTime = 0;
	}

	private static void checkSaving(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			ItemStack totem = new ItemStack(ExtraItems.TOTEM);
			check(totem.getMaxStackSize() == 1 && totem.getRarity() == EnumRarity.UNCOMMON, "a totem should be alone and uncommon");
			hold(player, totem);
			player.addPotionEffect(new PotionEffect(Potion.poison.id, 600));
			player.addPotionEffect(new PotionEffect(Potion.nightVision.id, 600));
			player.attackEntityFrom(DamageSource.generic, 5.0F);
			check(player.getHeldItem() != null && player.getHealth() == 15.0F, "a wound should not use the totem");
			player.hurtResistantTime = 0;
			check(player.attackEntityFrom(DamageSource.generic, DEADLY), "the player should be hit");
			check(player.isEntityAlive() && player.getHealth() == 1.0F, "the totem should leave the player half a heart, not " + player.getHealth());
			check(player.getHeldItem() == null, "the totem should be used up");
			List<String> effects = new ArrayList<>();
			for (PotionEffect effect : player.getActivePotionEffects()) {
				effects.add(effect.getEffectName() + " " + effect.getAmplifier() + " " + effect.getDuration());
			}
			effects.sort(null);
			LOGGER.info("The effects of a totem: {}", effects);
			check(effects.toString().equals("[potion.absorption 1 100, potion.fireResistance 0 800, potion.regeneration 1 900]"),
					"a totem should have other effects than " + effects);
			player.clearActivePotions();
			player.setAbsorptionAmount(0.0F);
			player.setHealth(player.getMaxHealth());
		});
	}

	/** Mobs hold totems too. Nothing helps against the void, and a chest is no hand. */
	private static void checkMobs(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityZombie saved = zombie(server, new ItemStack(ExtraItems.TOTEM));
			saved.attackEntityFrom(DamageSource.generic, DEADLY);
			check(saved.isEntityAlive() && saved.getHealth() == 1.0F && saved.getHeldItem() == null, "a totem should save a zombie");
			saved.hurtResistantTime = 0;
			saved.clearActivePotions();
			saved.setAbsorptionAmount(0.0F);
			saved.attackEntityFrom(DamageSource.generic, DEADLY);
			check(!saved.isEntityAlive(), "but only once");
			EntityZombie fallen = zombie(server, new ItemStack(ExtraItems.TOTEM));
			fallen.attackEntityFrom(DamageSource.outOfWorld, DEADLY);
			check(!fallen.isEntityAlive() && fallen.getHeldItem() != null, "nothing should save anyone from the void");
			EntityZombie other = zombie(server, new ItemStack(Items.apple));
			other.setCurrentItemOrArmor(4, new ItemStack(ExtraItems.TOTEM));
			other.attackEntityFrom(DamageSource.generic, DEADLY);
			check(!other.isEntityAlive(), "only a totem in the hand should help");
			for (EntityZombie zombie : new EntityZombie[] {saved, fallen, other}) {
				zombie.setDead();
			}
		});
	}

	private static EntityZombie zombie(final net.minecraft.server.MinecraftServer server, final ItemStack held) {
		EntityZombie zombie = new EntityZombie(world(server));
		zombie.setPosition(6.5, TestWorld.GROUND, 0.5);
		zombie.setCurrentItemOrArmor(0, held);
		return zombie;
	}

	// Sparks

	/** Everything of the class {@code name} that the game shows as particles. */
	private static List<EntityFX> effects(final Minecraft client, final String name) {
		List<EntityFX> found = new ArrayList<>();
		for (List<?>[] layer : (List<?>[][]) Internals.get(client.effectRenderer, EffectRenderer.class, "fxLayers")) {
			for (List<?> effects : layer) {
				for (Object effect : effects) {
					if (effect.getClass().getName().endsWith("TotemParticles$" + name)) {
						found.add((EntityFX) effect);
					}
				}
			}
		}
		return found;
	}

	/** Waits until nothing is seen anymore of the totems before. */
	private static void waitForRest(final ClientGameTestContext context) {
		TestWorld.waitForAnswer(context, 3);
		context.waitFor("the end of the last totem", client -> effects(client, "Source").isEmpty() && effects(client, "Spark").isEmpty() && shown() == null);
	}

	private static void checkSparks(final ClientGameTestContext context) {
		waitForRest(context);
		int id = context.computeOnServer(server -> {
			EntityZombie zombie = zombie(server, null);
			zombie.setPosition(0.5, TestWorld.GROUND, 6.5);
			zombie.tasks.taskEntries.clear();
			zombie.targetTasks.taskEntries.clear();
			world(server).spawnEntityInWorld(zombie);
			return zombie.getEntityId();
		});
		context.waitFor("the zombie", client -> client.theWorld.getEntityByID(id) != null);
		PlayedSounds.take(context);
		context.runOnClient(client -> TotemAnimation.start(client.theWorld.getEntityByID(id)));
		List<ISound> sounds = PlayedSounds.take(context);
		check(sounds.size() == 1 && sounds.get(0).getSoundLocation().getResourcePath().equals("item.totem.use")
				&& Math.abs(sounds.get(0).getZPosF() - 6.5F) < 0.5F, "the totem should be heard where the zombie is");
		check(context.computeOnClient(client -> shown() == null), "the player should not see the zombie's totem");
		context.waitTick();
		context.runOnClient(client -> {
			Entity zombie = client.theWorld.getEntityByID(id);
			List<EntityFX> sparks = effects(client, "Spark");
			check(sparks.size() > 1 && sparks.size() <= 16, "up to 16 sparks should fly in a tick, not " + sparks.size());
			for (EntityFX spark : sparks) {
				check(spark.posX - spark.motionX < 100.0 && spark.getDistanceToEntity(zombie) < 4.0, "they should start at the zombie");
			}
		});
		context.waitTicks(EMITTING_TICKS - 2);
		check(context.computeOnClient(client -> effects(client, "Source").size()) == 1, "the zombie should still give off sparks");
		context.waitTicks(3);
		context.runOnClient(client -> {
			List<EntityFX> sparks = effects(client, "Spark");
			long yellow = sparks.stream().filter(spark -> spark.getRedColorF() > 0.5F).count();
			LOGGER.info("A totem gives off {} sparks, {} of them yellow", sparks.size(), yellow);
			// A bit more than half of 480 tries, and a quarter of that.
			check(effects(client, "Source").isEmpty() && sparks.size() > 200 && sparks.size() < 305, "there should not be " + sparks.size() + " sparks");
			check(yellow > sparks.size() / 8 && yellow < sparks.size() / 2.5, "a quarter of the sparks should be yellow, not " + yellow);
			for (EntityFX spark : sparks) {
				boolean isYellow = spark.getRedColorF() > 0.5F;
				check(isYellow ? isBetween(spark.getRedColorF(), 0.6F, 0.8F) && isBetween(spark.getGreenColorF(), 0.6F, 0.9F)
						: isBetween(spark.getRedColorF(), 0.1F, 0.3F) && isBetween(spark.getGreenColorF(), 0.4F, 0.7F), "a spark has a wrong color");
				check(isBetween(spark.getBlueColorF(), 0.0F, 0.2F) && spark.getBrightnessForRender(1.0F) == 0xF000F0, "sparks should glow");
				int icon = (int) Internals.get(spark, EntityFX.class, "particleTextureIndexX")
						+ 16 * (int) Internals.get(spark, EntityFX.class, "particleTextureIndexY");
				check(icon >= FIRST_ICON && icon <= LAST_ICON, "a spark should not look like " + icon);
				int life = (int) Internals.get(spark, EntityFX.class, "particleMaxAge");
				check(life >= SHORTEST_LIFE && life <= LONGEST_LIFE, "a spark should not last for " + life + " ticks");
			}
			// Its fall: gravity first, then the way, and then the air.
			EntityFX spark = sparks.get(sparks.size() - 1);
			spark.onGround = false;
			spark.setPosition(0.0, 50.0, 0.0);
			spark.motionX = 0.5;
			spark.motionY = 1.0;
			spark.onUpdate();
			check(Math.abs(spark.posY - 50.95) < PRECISION && Math.abs(spark.motionY - 0.57) < PRECISION && Math.abs(spark.motionX - 0.3) < PRECISION,
					"a spark should not fly to " + spark.posY + " at " + spark.motionY);
		});
		waitForRest(context);
		context.runOnServer(server -> world(server).getEntityByID(id).setDead());
	}

	private static boolean isBetween(final float value, final float least, final float most) {
		return value >= least - PRECISION && value <= most + PRECISION;
	}

	// The totem in front of the player

	private static ItemStack shown() {
		return (ItemStack) Internals.get(null, TotemAnimation.class, "shown");
	}

	private static void checkOwn(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			ItemStack totem = new ItemStack(ExtraItems.TOTEM);
			totem.setStackDisplayName("Mine");
			hold(player(server), totem);
		});
		context.waitFor("the totem in the player's hand", client -> client.thePlayer.getHeldItem() != null);
		context.waitTicks(10);
		PlayedSounds.take(context);
		context.runOnServer(server -> player(server).attackEntityFrom(DamageSource.generic, DEADLY));
		context.waitFor("the totem to help", client -> shown() != null);
		check(context.computeOnClient(client -> client.thePlayer.isEntityAlive()) && PlayedSounds.takeNames(context, "").equals("item.totem.use"),
				"the player should hear the totem");
		context.runOnClient(client -> {
			check(shown().getDisplayName().equals("Mine"), "the player's own totem should be shown, with its name and shimmer");
			for (int left : new int[] {40, 35, 20, 3}) {
				Internals.set(null, TotemAnimation.class, "ticksLeft", left);
				Internals.set(null, TotemAnimation.class, "offsetX", 0.5F);
				Internals.set(null, TotemAnimation.class, "offsetY", -1.0F);
				List<DrawnItem> items = DrawnItems.of(() -> TotemAnimation.draw(0.5F));
				check(items.size() == 1, "the totem should be drawn once");
				Matrix4f expected = place(client, (SHOWN_TICKS - left + 0.5) / SHOWN_TICKS);
				double difference = ModelView.difference(items.get(0).place, expected);
				LOGGER.info("With {} ticks left, the totem is {} away from its place", left, difference);
				check(difference < 1.0E-3, "with " + left + " ticks left, the totem should be at\n" + expected + "but is at\n" + items.get(0).place);
			}
			client.gameSettings.hideGUI = true;
			check(DrawnItems.of(() -> TotemAnimation.draw(0.5F)).isEmpty(), "a hidden interface should hide the totem");
			client.gameSettings.hideGUI = false;
			Internals.set(null, TotemAnimation.class, "ticksLeft", 25);
		});
		context.waitForFrames(2);
		context.takeScreenshot("version-extra-totem");
		int left = context.computeOnClient(client -> (int) Internals.get(null, TotemAnimation.class, "ticksLeft"));
		check(left < 25 && left > 0, "the totem should go on with its way");
		context.waitTicks(left - 1);
		check(context.computeOnClient(client -> shown() != null), "the totem should be there for its whole time");
		context.waitTicks(1);
		check(context.computeOnClient(client -> shown() == null), "and then leave");
	}

	/** {@code ScreenEffectRenderer.renderItemActivationAnimation}, after {@code part} of the time. */
	private static Matrix4f place(final Minecraft client, final double part) {
		double smooth = 10.25 * Math.pow(part, 5.0) - 24.95 * Math.pow(part, 4.0) + 25.5 * Math.pow(part, 3.0) - 13.8 * part * part + 4.0 * part;
		double angle = smooth * Math.PI;
		double aside = Math.abs(Math.sin(2.0 * angle)) * 0.3;
		double wobble = 6.0 * Math.cos(part * 8.0);
		return ModelView.of(() -> {
			GlStateManager.translate(0.5 * aside * client.displayWidth / client.displayHeight, -aside, -10.0 + 9.0 * Math.sin(angle));
			GlStateManager.scale(0.8F, 0.8F, 0.8F);
			GlStateManager.rotate((float) (900.0 * Math.abs(Math.sin(angle))), 0.0F, 1.0F, 0.0F);
			GlStateManager.rotate((float) wobble, 1.0F, 0.0F, 0.0F);
			GlStateManager.rotate((float) wobble, 0.0F, 0.0F, 1.0F);
			GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
		});
	}

	/** Someone else's totem is seen and heard, but does not come close. */
	private static void checkOthers(final ClientGameTestContext context) {
		waitForRest(context);
		int id = SecondPlayer.join(context, other -> other.setPosition(0.5, TestWorld.GROUND, 8.5));
		context.waitTicks(5);
		PlayedSounds.take(context);
		context.runOnServer(server -> {
			EntityPlayerMP other = SecondPlayer.get(server, id);
			other.capabilities.disableDamage = false;
			other.capabilities.isCreativeMode = false;
			hold(other, new ItemStack(ExtraItems.TOTEM));
			Internals.set(other, EntityPlayerMP.class, "respawnInvulnerabilityTicks", 0);
			other.attackEntityFrom(DamageSource.generic, DEADLY);
			check(other.isEntityAlive(), "the other player should be saved");
		});
		context.waitFor("the other player's sparks", client -> !effects(client, "Spark").isEmpty());
		check(PlayedSounds.takeNames(context, "item.totem.").equals("use") && context.computeOnClient(client -> shown() == null),
				"the other player's totem should only be heard");
		SecondPlayer.leave(context, id);
	}
}
