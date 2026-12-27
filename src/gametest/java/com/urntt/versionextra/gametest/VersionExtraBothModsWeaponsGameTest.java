package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.HeldPlaces.display;
import static com.urntt.versionextra.gametest.TestWorld.GROUND;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;
import static com.urntt.versionextra.gametest.VersionExtraBothModsGameTest.NEWER;
import static com.urntt.versionextra.gametest.VersionExtraBothModsGameTest.OLDER;
import static com.urntt.versionextra.gametest.VersionExtraBothModsGameTest.choose;
import static com.urntt.versionextra.gametest.VersionExtraBothModsGameTest.hold;
import static com.urntt.versionextra.gametest.VersionExtraBothModsGameTest.setOption;

import com.urntt.versionextra.arrow.EntitySpectralArrow;
import com.urntt.versionextra.crossbow.CrossbowLoad;
import com.urntt.versionextra.crossbow.ItemCrossbow;
import com.urntt.versionextra.effect.ExtraEffect;
import com.urntt.versionextra.enchantment.ExtraEnchantment;
import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.potion.ExtraPotion;
import com.urntt.versionextra.spear.SpearKind;
import com.urntt.versionextra.spear.Stab;

import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Loader;
import org.lwjgl.util.vector.Matrix4f;

/** Checks this mod's weapons, arrows, and potions together with urntt/version-forge. Without that mod, there is nothing to check. */
final class VersionExtraBothModsWeaponsGameTest implements ClientGameTest {
	private static final String PACKAGE = "com.urntt.version.";
	private static final String[] FEATURES = {"OFFHAND", "WEAPONS", "ARMOR", "TOOLTIP_ATTRIBUTES", "GLOWING", "TIPPED_ARROWS", "LINGERING_POTIONS"};
	private static final double HEALTH = 100.0;
	private static final double PRECISION = 1.0E-4;
	private static final int ALL_TICKS = 72000;
	private static final int AWKWARD_SPLASH = 16400;
	private static final int DRINKABLE = 8192;

	@Override
	public void run(final ClientGameTestContext context) {
		if (!Loader.isModLoaded("version")) {
			LOGGER.info("urntt/version-forge is not here, so there is nothing to check with it");
			return;
		}
		context.createWorld();
		TestWorld.moveToOrigin(context);
		for (String feature : FEATURES) {
			choose(context, feature, NEWER);
		}
		TestWorld.waitForAnswer(context, 3);
		context.runOnServer(VersionExtraBothModsWeaponsGameTest::checkDamage);
		context.runOnServer(VersionExtraBothModsWeaponsGameTest::checkBreach);
		context.runOnServer(VersionExtraBothModsWeaponsGameTest::checkSpeed);
		context.runOnServer(VersionExtraBothModsWeaponsGameTest::checkAmmunition);
		// Arrows with Piercing hit in their own way.
		for (int piercing = 0; piercing <= 1; piercing++) {
			int level = piercing;
			context.runOnServer(server -> checkTip(server, level));
		}
		context.runOnServer(VersionExtraBothModsWeaponsGameTest::checkGlowing);
		checkStrength(context);
		checkTooltips(context);
		checkPotions(context);
		checkIcons(context);
		checkOtherHand(context);
		checkLeft(context, true);
		checkLeft(context, false);
		for (String feature : FEATURES) {
			choose(context, feature, OLDER);
		}
		context.leaveWorld();
	}

	/** Calls a method of the other mod, which this one is built without. */
	private static Object ask(final String owner, final String name, final Object target, final Class<?>[] types, final Object... arguments) {
		try {
			return Class.forName(PACKAGE + owner).getMethod(name, types).invoke(target, arguments);
		} catch (InvocationTargetException e) {
			throw new AssertionError(e.getCause());
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static ItemStack enchanted(final Item item, final ExtraEnchantment enchantment, final int level) {
		ItemStack stack = new ItemStack(item);
		if (level > 0) {
			stack.addEnchantment(enchantment, level);
		}
		return stack;
	}

	private static void take(final EntityPlayerMP player, final ItemStack stack) {
		player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
		// Lets the item count, as the next tick would.
		player.onUpdateEntity();
		player.fallDistance = 0.0F;
	}

	private static EntityPig pig(final World world, final double z) {
		EntityPig pig = new EntityPig(world);
		pig.setLocationAndAngles(0.5, GROUND, z, 0.0F, 0.0F);
		pig.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(HEALTH);
		pig.setHealth((float) HEALTH);
		return pig;
	}

	private static float hurt(final EntityLivingBase entity) {
		return (float) HEALTH - entity.getHealth();
	}

	private static float hit(final EntityPlayerMP player, final ItemStack weapon) {
		take(player, weapon);
		EntityPig pig = pig(player.worldObj, 2.5);
		player.attackTargetEntityWithCurrentItem(pig);
		return hurt(pig);
	}

	private static void checkDamage(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		String hurt = Stream.of(ExtraItems.MACE, ExtraItems.TRIDENT, ExtraItems.CROSSBOW).map(weapon -> String.valueOf(hit(player, new ItemStack(weapon))))
				.collect(Collectors.joining(" "));
		String damages = Arrays.stream(SpearKind.values()).map(kind -> {
			take(player, new ItemStack(ExtraItems.spear(kind)));
			return String.valueOf(player.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
		}).collect(Collectors.joining(" "));
		LOGGER.info("What a mace, a trident, and a crossbow take: {}; what stabs of spears take: {}", hurt, damages);
		check(hurt.equals("6.0 9.0 1.0"), "the weapons should not take " + hurt);
		check(damages.equals("1.0 2.0 2.0 3.0 1.0 4.0 5.0"), "the spears should not take " + damages);
	}

	/** Breach gets back 15 percent of the damage for each level, whatever the other mod's armor leaves. */
	private static void checkBreach(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		StringBuilder results = new StringBuilder();
		for (int level = 0; level < 5; level += 2) {
			EntityPig pig = pig(player.worldObj, 2.5);
			Item[] armor = {Items.diamond_boots, Items.diamond_leggings, Items.diamond_chestplate, Items.diamond_helmet};
			for (int slot = 0; slot < armor.length; slot++) {
				pig.setCurrentItemOrArmor(slot + 1, new ItemStack(armor[slot]));
			}
			take(player, enchanted(ExtraItems.MACE, ExtraEnchantment.BREACH, level));
			player.attackTargetEntityWithCurrentItem(pig);
			results.append(String.format(Locale.ROOT, "%.3f ", hurt(pig)));
		}
		LOGGER.info("What Breach 0, II, and IV take through diamond armor: {}", results);
		// 20 points with a toughness of 8 are 20 - 6 / 4 against 6, of which each takes 4 percent.
		check(results.toString().equals("1.560 3.360 5.160 "), "the newer armor should not leave " + results);
	}

	private static double fullStrengthTicks(final EntityPlayer player) {
		return (double) ask("combat.AttackSpeeds", "fullStrengthTicks", null, new Class<?>[] {EntityPlayer.class}, player);
	}

	/** How many ticks each weapon needs: 20 for each attack a second. */
	private static void checkSpeed(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		StringBuilder found = new StringBuilder();
		for (Item weapon : new Item[] {ExtraItems.MACE, ExtraItems.TRIDENT, ExtraItems.CROSSBOW, ExtraItems.COPPER_SWORD, ExtraItems.COPPER_AXE,
				ExtraItems.COPPER_HOE, ExtraItems.NETHERITE_AXE, ExtraItems.NETHERITE_HOE}) {
			take(player, new ItemStack(weapon));
			found.append(String.format(Locale.ROOT, "%.2f ", fullStrengthTicks(player)));
		}
		for (SpearKind kind : SpearKind.values()) {
			take(player, new ItemStack(ExtraItems.spear(kind)));
			found.append(String.format(Locale.ROOT, "%.0f ", fullStrengthTicks(player)));
		}
		take(player, null);
		LOGGER.info("How many ticks each weapon needs until it has its full strength again: {}", found);
		check(found.toString().equals("33.33 18.18 5.00 12.50 25.00 10.00 20.00 5.00 13 15 17 19 19 21 23 "), "the weapons should not need " + found);
	}

	private static ItemStack tipped(final ItemStack potion, final int count) {
		return (ItemStack) ask("potion.PotionItems", "tipped", null, new Class<?>[] {ItemStack.class, int.class}, potion, count);
	}

	private static ItemStack potion(final ExtraPotion potion, final boolean isSplash) {
		return new ItemStack(Items.potionitem, 1, potion.brew(isSplash ? AWKWARD_SPLASH : DRINKABLE));
	}

	private static void load(final EntityPlayerMP player, final ItemStack crossbow) {
		take(player, crossbow);
		crossbow.useItemRightClick(player.worldObj, player);
		for (int tick = 0; tick < 25; tick++) {
			crossbow.getItem().onUsingTick(crossbow, player, ALL_TICKS - tick);
		}
		crossbow.getItem().onPlayerStoppedUsing(crossbow, player.worldObj, player, ALL_TICKS - 25);
		player.clearItemInUse();
	}

	private static List<Entity> shot(final MinecraftServer server) {
		List<Entity> shot = world(server).getEntities(EntityArrow.class, Entity::isEntityAlive).stream().map(Entity.class::cast).collect(Collectors.toList());
		shot.forEach(Entity::setDead);
		return shot;
	}

	/** What is in the offhand comes first, for a crossbow as well as for a bow. */
	private static void checkAmmunition(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		player.inventory.setInventorySlotContents(9, new ItemStack(Items.arrow, 5));
		Hands.get().setOffhand(player, new ItemStack(ExtraItems.SPECTRAL_ARROW, 2));
		ItemStack crossbow = new ItemStack(ExtraItems.CROSSBOW);
		load(player, crossbow);
		String loaded = CrossbowLoad.of(crossbow).stream().map(projectile -> projectile.stack.getItem() == ExtraItems.SPECTRAL_ARROW ? "spectral" : "other")
				.collect(Collectors.joining(" "));
		check(loaded.equals("spectral") && Hands.get().offhand(player).stackSize == 1, "the offhand's arrow should be loaded, not " + loaded);
		ItemStack bow = new ItemStack(Items.bow);
		take(player, bow);
		bow.getItem().onPlayerStoppedUsing(bow, player.worldObj, player, ALL_TICKS - 20);
		List<Entity> shot = shot(server);
		check(shot.size() == 1 && shot.get(0) instanceof EntitySpectralArrow, "a bow should shoot the offhand's spectral arrow, not " + shot);
		check(Hands.get().offhand(player) == null && player.inventory.getStackInSlot(9).stackSize == 5, "the last one should be gone, and no other");
		player.inventory.clear();
	}

	/** Crossbows shoot the other mod's tipped arrows, whose potion does an eighth of what it does to whoever drinks it. */
	private static void checkTip(final MinecraftServer server, final int piercing) {
		EntityPlayerMP player = player(server);
		// Down to the pig, which is less than one block high.
		player.playerNetServerHandler.setPlayerLocation(0.5, GROUND, 0.5, 0.0F, 12.0F);
		Hands.get().setOffhand(player, tipped(potion(ExtraPotion.TURTLE_MASTER, false), 1));
		ItemStack crossbow = new ItemStack(ExtraItems.CROSSBOW);
		if (piercing > 0) {
			crossbow.addEnchantment(ExtraEnchantment.PIERCING, piercing);
		}
		load(player, crossbow);
		check(ItemCrossbow.isLoaded(crossbow) && Hands.get().offhand(player) == null, "a tipped arrow should be loaded");
		EntityPig pig = pig(player.worldObj, 5.5);
		world(server).spawnEntityInWorld(pig);
		player.theItemInWorldManager.tryUseItem(player, player.worldObj, crossbow);
		List<EntityArrow> arrows = world(server).getEntities(EntityArrow.class, Entity::isEntityAlive);
		check(arrows.size() == 1, "one arrow should fly, not " + arrows);
		for (int tick = 0; tick < 10 && hurt(pig) == 0.0F; tick++) {
			arrows.get(0).onUpdate();
		}
		String effects = pig.getActivePotionEffects().stream().map(effect -> effect.getPotionID() + " " + effect.getAmplifier() + " " + effect.getDuration())
				.sorted().collect(Collectors.joining("; "));
		LOGGER.info("What an arrow of the turtle master from a crossbow with Piercing {} does: {} and {}", piercing, hurt(pig), effects);
		check(hurt(pig) > 0.0F && effects.equals("11 2 50; 2 3 50"), "it should slow down and protect with Piercing " + piercing + ", not " + effects);
		pig.setDead();
		shot(server);
		player.inventory.clear();
	}

	private static Potion glowing() {
		try {
			return (Potion) Class.forName(PACKAGE + "effect.NewerEffect").getField("GLOWING").get(null);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void checkGlowing(final MinecraftServer server) {
		EntityPig pig = pig(world(server), 5.5);
		world(server).spawnEntityInWorld(pig);
		EntitySpectralArrow arrow = new EntitySpectralArrow(world(server), 0.5, GROUND + 0.5, 3.5);
		arrow.motionZ = 1.0;
		world(server).spawnEntityInWorld(arrow);
		for (int tick = 0; tick < 5 && hurt(pig) == 0.0F; tick++) {
			arrow.onUpdate();
		}
		PotionEffect effect = pig.getActivePotionEffect(glowing());
		check(hurt(pig) > 0.0F && effect != null && effect.getDuration() == 200, "whom a spectral arrow hurts should glow for 200 ticks, not " + effect);
		pig.setDead();
		arrow.setDead();
	}

	private static float strength(final EntityPlayer player) {
		Object strength = ask("combat.AttackStrength", "of", null, new Class<?>[] {EntityPlayer.class}, player);
		return (float) ask("combat.AttackStrength", "scale", strength, new Class<?>[] {EntityPlayer.class, float.class}, player, 0.0F);
	}

	/** A stab lets the other mod's attack strength start again, on both sides. */
	private static void checkStrength(final ClientGameTestContext context) {
		choose(context, "ATTACK_COOLDOWN", NEWER);
		hold(context, new ItemStack(ExtraItems.spear(SpearKind.IRON)), null);
		context.waitFor("the full strength", client -> strength(client.thePlayer) == 1.0F);
		TestWorld.waitForAnswer(context, 25);
		check(context.<Boolean>computeOnServer(server -> strength(player(server)) == 1.0F), "the server should agree");
		context.runOnClient(client -> {
			Stab.click(client.thePlayer, client.thePlayer.getHeldItem());
			check(strength(client.thePlayer) == 0.0F, "a stab should take the strength on the client");
		});
		context.runOnServer(server -> {
			Stab.attack(player(server));
			check(strength(player(server)) == 0.0F, "and on the server");
		});
		choose(context, "ATTACK_COOLDOWN", OLDER);
	}

	private static String tooltip(final Minecraft client, final ItemStack stack) {
		return stack.getTooltip(client.thePlayer, false).stream().map(EnumChatFormatting::getTextWithoutFormattingCodes).collect(Collectors.joining("|"));
	}

	private static void checkTooltips(final ClientGameTestContext context) {
		choose(context, "ATTACK_COOLDOWN", NEWER);
		TestWorld.waitForAnswer(context, 2);
		String found = context.computeOnClient(client -> Stream.of(ExtraItems.MACE, ExtraItems.TRIDENT, ExtraItems.spear(SpearKind.IRON), ExtraItems.CROSSBOW)
				.map(item -> tooltip(client, new ItemStack(item))).collect(Collectors.joining("\n")));
		choose(context, "ATTACK_COOLDOWN", OLDER);
		LOGGER.info("The tooltips of a mace, a trident, a spear, and a crossbow:\n{}", found);
		check(found.equals("Mace||When in Main Hand:| 6 Attack Damage| 0.6 Attack Speed\nTrident||When in Main Hand:| 9 Attack Damage| 1.1 Attack Speed\n"
				+ "Iron Spear||When in Main Hand:| 3 Attack Damage| 1.05 Attack Speed\nCrossbow"), "the tooltips should not be\n" + found);
	}

	/** The other mod makes arrows and clouds of this one's potions. */
	private static void checkPotions(final ClientGameTestContext context) {
		String found = context.computeOnClient(client -> Arrays.stream(ExtraPotion.values()).map(potion -> {
			ItemStack arrow = tipped(potion(potion, false), 1);
			ItemStack cloud = (ItemStack) ask("combat.OtherEquipment", "lingering", null, new Class<?>[] {ItemStack.class}, potion(potion, true));
			return arrow.getDisplayName() + " " + lasts(arrow) + ", " + cloud.getDisplayName() + " " + lasts(cloud);
		}).collect(Collectors.joining("\n")));
		LOGGER.info("The arrows and lingering potions of each potion:\n{}", found);
		check(found.equals("Arrow of the Turtle Master 50 50, Lingering Potion of the Turtle Master 100 100\n"
				+ "Arrow of Wind Charging 450, Lingering Potion of Wind Charging 900\nArrow of Weaving 450, Lingering Potion of Weaving 900\n"
				+ "Arrow of Oozing 450, Lingering Potion of Oozing 900\nArrow of Infestation 450, Lingering Potion of Infestation 900"),
				"the arrows and clouds should not be\n" + found);
	}

	private static String lasts(final ItemStack potion) {
		List<?> effects = (List<?>) ask("potion.PotionItems", "effects", null, new Class<?>[] {ItemStack.class}, potion);
		return effects.stream().map(effect -> String.valueOf(((PotionEffect) effect).getDuration())).collect(Collectors.joining(" "));
	}

	private static void checkIcons(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			for (ExtraEffect effect : ExtraEffect.all()) {
				List<String> textures = DrawnTextures.of(() -> ask("client.hud.ActiveEffects", "drawIcon", null,
						new Class<?>[] {Potion.class, int.class, int.class, float.class}, effect, 5, 7, 1.0F));
				check(textures.equals(Arrays.asList(effect.icon().getResourcePath())), effect.getName() + " should have its own picture, not " + textures);
			}
		});
	}

	/** Both arms hold a loaded crossbow, so nothing else is in view. */
	private static void checkOtherHand(final ClientGameTestContext context) {
		StringBuilder found = new StringBuilder();
		for (boolean isLoaded : new boolean[] {false, true}) {
			ItemStack crossbow = new ItemStack(ExtraItems.CROSSBOW);
			if (isLoaded) {
				loadWithArrow(context, crossbow);
			}
			hold(context, crossbow, new ItemStack(Items.stick));
			context.waitTicks(10);
			context.runOnClient(client -> found.append(inView(client)).append("; "));
			hold(context, new ItemStack(Items.stick), crossbow);
			context.waitTicks(10);
			context.runOnClient(client -> found.append(inView(client)).append("; "));
		}
		LOGGER.info("What is in view with a crossbow and a stick, and with a stick and a crossbow, first empty and then loaded: {}", found);
		// The offhand's crossbow is not in the way of a stick.
		check(found.toString().equals("crossbow stick; crossbow stick; crossbow; crossbow stick; "), "it should not be " + found);
	}

	private static void loadWithArrow(final ClientGameTestContext context, final ItemStack crossbow) {
		context.runOnServer(server -> {
			player(server).inventory.setInventorySlotContents(9, new ItemStack(Items.arrow));
			load(player(server), crossbow);
			check(ItemCrossbow.isLoaded(crossbow), "the crossbow should be loaded");
		});
	}

	private static String inView(final Minecraft client) {
		return String.join(" ", new TreeSet<>(DrawnItems.of(() -> client.getItemRenderer().renderItemInFirstPerson(1.0F)).stream()
				.map(item -> item.stack.getItem() == ExtraItems.CROSSBOW ? "crossbow" : "stick").collect(Collectors.toList())));
	}

	/** {@code ItemTransform.apply}: how the newer game holds something in the left hand that has these numbers for it. */
	private static Matrix4f left(final ClientGameTestContext context, final float rotationX, final float rotationY, final float rotationZ,
			final float x, final float y, final float z, final float scale) {
		return context.computeOnClient(client -> display(rotationX, -rotationY, -rotationZ, -x, y, z, scale));
	}

	/** What the newer game does the other way around with a left hand. */
	private static Matrix4f mirrored(final ClientGameTestContext context, final Runnable change) {
		return context.computeOnClient(client -> ModelView.of(() -> {
			GlStateManager.scale(-1.0F, 1.0F, 1.0F);
			change.run();
			GlStateManager.scale(-1.0F, 1.0F, 1.0F);
		}));
	}

	/** Weapons in the left hand, which is the main hand of left-handed players and the offhand of others. */
	private static void checkLeft(final ClientGameTestContext context, final boolean isMain) {
		setOption(context, "MAIN_HAND", isMain ? 1 : 0);
		String where = isMain ? " in the left main hand" : " in the offhand";
		// The shape of a trident is a block too high.
		Matrix4f low = context.computeOnClient(client -> ModelView.of(() -> GlStateManager.translate(0.0F, -1.0F, 0.0F)));
		show(context, isMain, new ItemStack(ExtraItems.MACE));
		expectLeft(context, "a mace" + where, left(context, 0.0F, 90.0F, -25.0F, 0.0F, 3.0F, 0.8F, 0.9F),
				left(context, 0.0F, 90.0F, -55.0F, 0.0F, 4.0F, 1.0F, 1.0F));
		context.takeScreenshot("version-extra-left-mace-" + (isMain ? "main" : "offhand"));
		Matrix4f trident = ModelView.multiply(left(context, 0.0F, 90.0F, -25.0F, 13.0F, 17.0F, 1.0F, 1.0F), low);
		show(context, isMain, new ItemStack(ExtraItems.TRIDENT));
		expectLeft(context, "a trident" + where, trident, ModelView.multiply(left(context, 0.0F, 60.0F, 0.0F, 3.0F, 17.0F, 12.0F, 1.0F), low));
		context.takeScreenshot("version-extra-left-trident-" + (isMain ? "main" : "offhand"));
		use(context, isMain, 30);
		Matrix4f raised = mirrored(context, () -> {
			GlStateManager.translate(-0.5F, 0.7F, 0.1F);
			GlStateManager.rotate(-55.0F, 1.0F, 0.0F, 0.0F);
			GlStateManager.rotate(35.3F, 0.0F, 1.0F, 0.0F);
			GlStateManager.rotate(-9.785F, 0.0F, 0.0F, 1.0F);
			GlStateManager.translate(0.0F, 0.0F, 0.2F);
			GlStateManager.scale(1.0F, 1.0F, 1.2F);
			GlStateManager.rotate(-45.0F, 0.0F, 1.0F, 0.0F);
		});
		// It shakes by up to 0.0036.
		expectLeft(context, "a raised trident" + where, ModelView.multiply(raised, trident),
				ModelView.multiply(left(context, 0.0F, 90.0F, 180.0F, 8.0F, -17.0F, -7.0F, 1.0F), low), 0.01);
		context.runOnClient(client -> client.thePlayer.clearItemInUse());
		show(context, isMain, new ItemStack(ExtraItems.SPYGLASS));
		expectLeft(context, "a spyglass" + where, new Matrix4f(), left(context, 0.0F, 0.0F, 0.0F, 0.0F, -2.0F, 0.0F, 1.0F));
		context.takeScreenshot("version-extra-left-spyglass-" + (isMain ? "main" : "offhand"));
		show(context, isMain, new ItemStack(ExtraItems.spear(SpearKind.IRON)));
		Matrix4f thin = context.computeOnClient(client -> ModelView.of(() -> GlStateManager.scale(1.0F, 1.0F, 0.5F)));
		expectLeft(context, "a spear" + where, ModelView.multiply(left(context, -20.0F, -90.0F, 35.0F, 3.13F, 2.0F, 0.13F, 1.36F), thin),
				ModelView.multiply(left(context, 5.0F, -270.0F, 40.0F, 0.0F, 2.0F, 2.0F, 1.7F), thin));
		context.takeScreenshot("version-extra-left-spear-" + (isMain ? "main" : "offhand"));
		Matrix4f crossbow = left(context, -90.0F, 0.0F, 35.0F, 1.13F, 3.2F, 1.13F, 0.68F);
		Matrix4f outside = left(context, -90.0F, 0.0F, 30.0F, 2.0F, 0.1F, -3.0F, 0.9F);
		show(context, isMain, new ItemStack(ExtraItems.CROSSBOW));
		expectLeft(context, "a crossbow" + where, crossbow, outside);
		context.takeScreenshot("version-extra-left-crossbow-" + (isMain ? "main" : "offhand"));
		ItemStack loaded = new ItemStack(ExtraItems.CROSSBOW);
		loadWithArrow(context, loaded);
		show(context, isMain, loaded);
		Matrix4f middle = mirrored(context, () -> {
			GlStateManager.translate(-0.641864F, 0.0F, 0.0F);
			GlStateManager.rotate(10.0F, 0.0F, 1.0F, 0.0F);
		});
		expectLeft(context, "a loaded crossbow" + where, isMain ? ModelView.multiply(middle, crossbow) : crossbow, outside);
		context.takeScreenshot("version-extra-left-crossbow-loaded-" + (isMain ? "main" : "offhand"));
		hold(context, null, null);
		setOption(context, "MAIN_HAND", 0);
	}

	private static void show(final ClientGameTestContext context, final boolean isMain, final ItemStack stack) {
		hold(context, isMain ? stack : null, isMain ? null : stack);
		context.waitTicks(12);
	}

	/** Lets the client believe that the player has used what they hold for {@code ticks}. */
	private static void use(final ClientGameTestContext context, final boolean isMain, final int ticks) {
		context.runOnClient(client -> {
			EntityPlayer player = client.thePlayer;
			ItemStack stack = isMain ? player.getHeldItem() : Hands.get().offhand(player);
			if (isMain) {
				player.setItemInUse(stack, ALL_TICKS - ticks);
			} else {
				ask("hand.Offhand", "act", null, new Class<?>[] {EntityPlayer.class, Runnable.class}, player,
						(Runnable) () -> player.setItemInUse(stack, ALL_TICKS - ticks));
			}
			check(player.isUsingItem() && Hands.get().usesOffhand(player) != isMain, "the item should be in use");
		});
	}

	private static void expectLeft(final ClientGameTestContext context, final String what, final Matrix4f own, final Matrix4f outside) {
		expectLeft(context, what, own, outside, PRECISION);
	}

	private static void expectLeft(final ClientGameTestContext context, final String what, final Matrix4f own, final Matrix4f outside,
			final double precision) {
		context.runOnClient(client -> {
			expect(what + " in first person", HeldPlaces.firstPerson(client, true), own, precision);
			expect(what + " in third person", HeldPlaces.thirdPerson(client, client.thePlayer, true), outside, PRECISION);
		});
	}

	private static void expect(final String what, final Matrix4f drawn, final Matrix4f expected, final double precision) {
		double difference = ModelView.difference(drawn, expected);
		LOGGER.info("{} is {} away from its place", what, difference);
		check(difference < precision, what + " should be drawn at\n" + expected + "but is at\n" + drawn);
	}
}
