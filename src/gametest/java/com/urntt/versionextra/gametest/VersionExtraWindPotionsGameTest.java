package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.Brewing.brew;
import static com.urntt.versionextra.gametest.Brewing.describe;
import static com.urntt.versionextra.gametest.Brewing.expect;
import static com.urntt.versionextra.gametest.Brewing.potion;
import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.GROUND;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.effect.ExtraEffect;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.potion.ExtraPotion;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntitySilverfish;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.WorldServer;

/** Checks the potions of wind charging, weaving, oozing, and infestation, and what their effects do. */
final class VersionExtraWindPotionsGameTest implements ClientGameTest {
	private static final int AWKWARD = 16;
	private static final int THROWN_AWKWARD = 16 | 16384;
	private static final double X = 20.5;
	private static final double Z = 20.5;
	/** How far slimes may have hopped away before the test counts them. */
	private static final double SLIMES_HOP = 16.0;
	private static final BlockPos PLACE = new BlockPos(X, GROUND, Z);
	private static final int DEATH_TICKS = 20;
	private static final int DEATHS = 40;
	private static final int HITS = 600;
	private static final ExtraPotion[] POTIONS = {ExtraPotion.WIND_CHARGED, ExtraPotion.WEAVING, ExtraPotion.OOZING, ExtraPotion.INFESTED};

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraWindPotionsGameTest::checkBrewing);
		checkNames(context);
		context.runOnServer(VersionExtraWindPotionsGameTest::checkWind);
		context.runOnServer(VersionExtraWindPotionsGameTest::checkWebs);
		context.runOnServer(VersionExtraWindPotionsGameTest::checkWebMovement);
		context.runOnServer(VersionExtraWindPotionsGameTest::checkSlimes);
		context.runOnServer(VersionExtraWindPotionsGameTest::checkSilverfish);
		context.runOnServer(VersionExtraWindPotionsGameTest::checkImmunity);
		checkPictures(context);
		checkPlayer(context, 0);
		checkPlayer(context, DEATH_TICKS + 10);
		context.leaveWorld();
	}

	private static void checkBrewing(final MinecraftServer server) {
		ItemStack[] ingredients = {new ItemStack(ExtraItems.BREEZE_ROD), new ItemStack(Blocks.web), new ItemStack(Blocks.slime_block), new ItemStack(Blocks.stone)};
		String[] names = {"wind_charged", "weaving", "oozing", "infested"};
		for (int kind = 0; kind < names.length; kind++) {
			String effect = "potion.version-extra." + names[kind] + " 1 for 3600";
			for (int other : new int[] {0, 32}) {
				check(brew(server, potion(other), ingredients[kind]) == null, "only awkward potions should become ones of " + names[kind] + ", not " + other);
			}
			ItemStack drinkable = brew(server, potion(AWKWARD), ingredients[kind]);
			expect(names[kind] + " in an awkward potion", drinkable, "drink: " + effect);
			expect(names[kind] + " in a thrown awkward potion", brew(server, potion(THROWN_AWKWARD), ingredients[kind]), "throw: " + effect);
			expect("gunpowder in " + names[kind], brew(server, drinkable, new ItemStack(Items.gunpowder)), "throw: " + effect);
			List<String> others = new ArrayList<>();
			for (Item item : Item.itemRegistry) {
				if (item != Items.gunpowder && brew(server, drinkable, new ItemStack(item)) != null) {
					others.add(item.getUnlocalizedName());
				}
			}
			check(others.isEmpty(), "nothing else should change the potion of " + names[kind] + ", but these do: " + others);
		}
		check(brew(server, potion(AWKWARD), new ItemStack(Blocks.stone, 1, 1)) == null, "granite should make nothing");
	}

	private static void checkNames(final ClientGameTestContext context) {
		checkNames(context, "Potion of Wind Charging|Wind Charged (3:00)|Splash Potion of Wind Charging; Potion of Weaving|Weaving (3:00)|Splash Potion of Weaving; "
				+ "Potion of Oozing|Oozing (3:00)|Splash Potion of Oozing; Potion of Infestation|Infested (3:00)|Splash Potion of Infestation; ");
		context.switchLanguage("zh_CN");
		checkNames(context, "蓄风药水|蓄风 (3:00)|喷溅型 蓄风药水; 盘丝药水|盘丝 (3:00)|喷溅型 盘丝药水; 渗浆药水|渗浆 (3:00)|喷溅型 渗浆药水; 虫蚀药水|寄生 (3:00)|喷溅型 虫蚀药水; ");
		context.switchLanguage("en_US");
	}

	private static void checkNames(final ClientGameTestContext context, final String expected) {
		String names = context.computeOnClient(client -> {
			StringBuilder texts = new StringBuilder();
			for (ExtraPotion potion : POTIONS) {
				texts.append(potion(potion.brew(AWKWARD)).getTooltip(client.thePlayer, false).stream()
						.map(EnumChatFormatting::getTextWithoutFormattingCodes).map(String::trim).filter(line -> !line.isEmpty())
						.collect(Collectors.joining("|"))).append('|').append(potion(potion.brew(THROWN_AWKWARD)).getDisplayName()).append("; ");
				List<ItemStack> listed = new ArrayList<>();
				Items.potionitem.getSubItems(Items.potionitem, null, listed);
				Set<String> own = listed.stream().filter(stack -> ExtraPotion.of(stack.getMetadata()) == potion).map(Brewing::describe)
						.collect(Collectors.toCollection(TreeSet::new));
				check(own.size() == 2 && listed.stream().filter(stack -> ExtraPotion.of(stack.getMetadata()) == potion).count() == 2,
						"the creative inventory should have two of " + potion + ", not " + own);
			}
			return texts.toString();
		});
		LOGGER.info("The potions are called {}", names);
		check(names.equals(expected), "the potions should be called " + expected + ", not " + names);
	}

	/** Lets {@code entity} die with {@code effect}, if any. */
	private static <T extends EntityLivingBase> T die(final WorldServer world, final T entity, final ExtraEffect effect) {
		entity.setPosition(X, GROUND, Z);
		if (effect != null) {
			entity.addPotionEffect(new PotionEffect(effect.id, 3600));
			check(entity.isPotionActive(effect), entity.getName() + " should have the effect");
		}
		entity.setHealth(0.0F);
		for (int tick = 0; tick < DEATH_TICKS; tick++) {
			check(!entity.isDead, "the body should stay for a second");
			entity.ticksExisted++;
			entity.onUpdate();
		}
		check(entity.isDead, "the body should be gone");
		return entity;
	}

	/** A burst that reaches three to five blocks pushes those around, but hurts nobody. */
	private static void checkWind(final MinecraftServer server) {
		WorldServer world = world(server);
		double least = 1.0;
		double most = 0.0;
		for (int death = 0; death < DEATHS; death++) {
			EntityPig near = new EntityPig(world);
			near.setPosition(X + 2.0, GROUND, Z);
			world.spawnEntityInWorld(near);
			die(world, new EntityPig(world), death == 0 ? null : ExtraEffect.WIND_CHARGED);
			check(near.getHealth() == near.getMaxHealth(), "it should hurt nobody");
			near.setDead();
			if (death == 0) {
				check(near.motionX == 0.0, "without the effect, nothing should happen");
				continue;
			}
			least = Math.min(least, near.motionX);
			most = Math.max(most, near.motionX);
		}
		LOGGER.info("Someone with the effect who dies pushes a pig two blocks away with {} to {}", least, most);
		// 1 - 2 / (2 * radius), about, with a radius from 3 to 5.
		check(least > 0.6 && least < 0.72 && most > 0.74 && most < 0.82, "it should push with 0.66 to 0.8, not " + least + " to " + most);
	}

	/** Two or three cobwebs, on the ground and in reach of one block. Only players leave them without the game rule. */
	private static void checkWebs(final MinecraftServer server) {
		WorldServer world = world(server);
		int[] counts = new int[5];
		Set<Integer> heights = new TreeSet<>();
		for (int death = 0; death < DEATHS; death++) {
			die(world, new EntityPig(world), ExtraEffect.WEAVING);
			counts[Math.min(takeWebs(world, heights), 4)]++;
		}
		world.getGameRules().setOrCreateGameRule("mobGriefing", "false");
		die(world, new EntityPig(world), ExtraEffect.WEAVING);
		int without = takeWebs(world, heights);
		world.getGameRules().setOrCreateGameRule("mobGriefing", "true");
		LOGGER.info("How many of {} who weave and die leave 0, 1, 2, 3, and more cobwebs: {}, at the heights {}, and without the game rule: {}", DEATHS,
				Arrays.toString(counts), heights, without);
		// It only looks at 15 random places, so once in a while it does not find enough.
		check(counts[0] + counts[1] <= 4 && counts[2] > 8 && counts[3] > 8 && counts[4] == 0 && heights.toString().equals("[0]") && without == 0, "there should be two or three on the ground, not "
				+ Arrays.toString(counts) + " at " + heights + ", and none without mobGriefing, not " + without);
	}

	private static int takeWebs(final WorldServer world, final Set<Integer> heights) {
		int count = 0;
		for (BlockPos pos : BlockPos.getAllInBox(PLACE.add(-3, -3, -3), PLACE.add(3, 3, 3))) {
			if (world.getBlockState(pos).getBlock() == Blocks.web) {
				check(Math.abs(pos.getX() - PLACE.getX()) <= 1 && Math.abs(pos.getZ() - PLACE.getZ()) <= 1, "the cobwebs should be near, not at " + pos);
				heights.add(pos.getY() - PLACE.getY());
				world.setBlockToAir(pos);
				count++;
			}
		}
		return count;
	}

	private static void checkWebMovement(final MinecraftServer server) {
		WorldServer world = world(server);
		StringBuilder moved = new StringBuilder();
		for (boolean isWeaving : new boolean[] {false, true}) {
			EntityPig pig = new EntityPig(world);
			pig.setPosition(X, GROUND + 5.0, Z);
			if (isWeaving) {
				pig.addPotionEffect(new PotionEffect(ExtraEffect.WEAVING.id, 100));
			}
			for (boolean isInWeb : new boolean[] {false, true}) {
				double[] before = {pig.posX, pig.posY, pig.posZ};
				if (isInWeb) {
					pig.setInWeb();
				}
				pig.moveEntity(0.4, -0.4, 0.2);
				moved.append(String.format(Locale.ROOT, "%.3f %.3f %.3f; ", pig.posX - before[0], pig.posY - before[1], pig.posZ - before[2]));
			}
		}
		LOGGER.info("How far one gets in the air and in a cobweb, and the same with the effect: {}", moved);
		check(moved.toString().equals("0.400 -0.400 0.200; 0.100 -0.020 0.050; 0.400 -0.400 0.200; 0.200 -0.100 0.100; "),
				"who weaves should get through cobwebs faster, not " + moved);
	}

	/** Two slimes, but not more than 24 in one place. urntt/version-forge adds the game rule for that, which has no limit at first. */
	private static void checkSlimes(final MinecraftServer server) {
		WorldServer world = world(server);
		if (world.getGameRules().hasRule("maxEntityCramming")) {
			check(countSlimes(world).equals("2 2 2 2 2 2"), "without a limit, there should always be two slimes");
			world.getGameRules().setOrCreateGameRule("maxEntityCramming", "24");
		}
		String counts = countSlimes(world);
		LOGGER.info("How many slimes are left behind with 0, 22, 23, 24, and 30 others, and by a creeper that explodes: {}", counts);
		check(counts.equals("2 2 1 0 0 2"), "the slimes should be 2 2 1 0 0 2, not " + counts);
	}

	private static String countSlimes(final WorldServer world) {
		StringBuilder counts = new StringBuilder();
		for (int before : new int[] {0, 22, 23, 24, 30}) {
			List<EntitySlime> others = new ArrayList<>();
			for (int number = 0; number < before; number++) {
				EntitySlime slime = new EntitySlime(world);
				slime.setPosition(X + 1.0, GROUND, Z);
				world.spawnEntityInWorld(slime);
				others.add(slime);
			}
			die(world, new EntityPig(world), ExtraEffect.OOZING);
			others.forEach(world::removeEntity);
			counts.append(takeSlimes(world)).append(' ');
		}
		EntityCreeper creeper = new EntityCreeper(world);
		creeper.setPosition(X, GROUND, Z);
		creeper.addPotionEffect(new PotionEffect(ExtraEffect.OOZING.id, 100));
		Internals.set(creeper, EntityCreeper.class, "explosionRadius", 0);
		Internals.call(Internals.method(EntityCreeper.class, "explode"), creeper);
		counts.append(takeSlimes(world));
		return counts.toString();
	}

	private static int takeSlimes(final WorldServer world) {
		int count = 0;
		for (EntitySlime slime : world.getEntities(EntitySlime.class, Entity::isEntityAlive)) {
			if (slime.getClass() == EntitySlime.class && Math.abs(slime.posX - X) < SLIMES_HOP && Math.abs(slime.posZ - Z) < SLIMES_HOP) {
				check(slime.getSlimeSize() == 2 && slime.getMaxHealth() == 4.0F && slime.getHealth() == 4.0F, "they should be of the middle size, not "
						+ slime.getSlimeSize());
				count++;
			}
			world.removeEntity(slime);
		}
		return count;
	}

	/** One in ten hits lets one or two out. */
	private static void checkSilverfish(final MinecraftServer server) {
		WorldServer world = world(server);
		StringBuilder results = new StringBuilder();
		for (boolean isInfested : new boolean[] {false, true}) {
			EntityPig pig = new EntityPig(world);
			pig.setPosition(X, GROUND, Z);
			if (isInfested) {
				pig.addPotionEffect(new PotionEffect(ExtraEffect.INFESTED.id, 3600));
			}
			int times = 0;
			Set<Integer> counts = new TreeSet<>();
			for (int hit = 0; hit < HITS; hit++) {
				pig.setHealth(pig.getMaxHealth());
				pig.hurtResistantTime = 0;
				pig.attackEntityFrom(DamageSource.generic, 1.0F);
				// Not hurt: nothing comes out.
				pig.attackEntityFrom(DamageSource.generic, 1.0F);
				List<EntitySilverfish> out = world.getEntities(EntitySilverfish.class, Entity::isEntityAlive);
				if (!out.isEmpty()) {
					times++;
					counts.add(out.size());
					double speed = Math.hypot(out.get(0).motionX, out.get(0).motionZ);
					check(Math.abs(speed - 0.3) < 0.01, "they should jump out with 0.3, not " + speed);
				}
				out.forEach(world::removeEntity);
			}
			results.append(times).append(counts).append(' ');
			if (isInfested) {
				check(times > HITS / 20 && times < HITS * 3 / 20, "one in ten hits should let some out, not " + times + " of " + HITS);
				check(counts.toString().equals("[1, 2]"), "it should be one or two, not " + counts);
			} else {
				check(times == 0, "without the effect, none should come out");
			}
		}
		LOGGER.info("How many of {} hits let silverfish out, without and with the effect, and how many: {}", HITS, results);
	}

	private static void checkImmunity(final MinecraftServer server) {
		WorldServer world = world(server);
		StringBuilder results = new StringBuilder();
		for (EntityLivingBase entity : new EntityLivingBase[] {new EntityPig(world), new EntitySlime(world), new EntityMagmaCube(world), new EntitySilverfish(world)}) {
			for (ExtraEffect effect : ExtraEffect.all()) {
				entity.addPotionEffect(new PotionEffect(effect.id, 100));
				results.append(entity.isPotionActive(effect) ? '+' : '-');
			}
			results.append(' ');
		}
		LOGGER.info("Which effects pigs, slimes, magma cubes, and silverfish can have: {}", results);
		check(results.toString().equals("++++ ++-+ ++++ +++- "), "slimes should not ooze and silverfish not be infested, not " + results);
	}

	private static void checkPictures(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			for (ExtraEffect effect : ExtraEffect.all()) {
				player(server).addPotionEffect(new PotionEffect(effect.id, 3600));
			}
		});
		context.waitFor("the effects", client -> client.thePlayer.getActivePotionEffects().size() == 4);
		context.setScreen(() -> new GuiInventory(Minecraft.getMinecraft().thePlayer));
		context.waitTicks(5);
		List<String> pictures = context.computeOnClient(client -> DrawnTextures.of(() -> client.currentScreen.drawScreen(0, 0, 1.0F)).stream()
				.filter(name -> name.contains("mob_effect")).distinct().sorted().collect(Collectors.toList()));
		LOGGER.info("The inventory shows the pictures {}", pictures);
		check(pictures.toString().equals("[textures/mob_effect/infested.png, textures/mob_effect/oozing.png, textures/mob_effect/weaving.png,"
				+ " textures/mob_effect/wind_charged.png]"), "the inventory should show all four effects, not " + pictures);
		context.takeScreenshot("version-extra-wind-effects");
		context.setScreen(() -> null);
		context.runOnServer(server -> player(server).clearActivePotions());
	}

	/** Players who come back before their body is gone leave everything once, and so do those who wait. */
	private static void checkPlayer(final ClientGameTestContext context, final int wait) {
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			world(server).getGameRules().setOrCreateGameRule("mobGriefing", "false");
			player.setPositionAndUpdate(X, GROUND, Z);
			player.addPotionEffect(new PotionEffect(ExtraEffect.OOZING.id, 3600));
			player.addPotionEffect(new PotionEffect(ExtraEffect.WEAVING.id, 3600));
			player.attackEntityFrom(DamageSource.outOfWorld, 100.0F);
		});
		context.waitFor("the player's death", client -> client.thePlayer.getHealth() <= 0.0F);
		TestWorld.waitForServer(context, wait);
		context.runOnClient(client -> client.thePlayer.respawnPlayer());
		context.waitFor("the player's return", client -> client.thePlayer != null && client.thePlayer.getHealth() > 0.0F);
		TestWorld.waitForAnswer(context, 3);
		String left = context.computeOnServer(server -> {
			world(server).getGameRules().setOrCreateGameRule("mobGriefing", "true");
			int slimes = takeSlimes(world(server));
			return slimes + " " + takeWebs(world(server), new TreeSet<>()) + " " + player(server).getActivePotionEffects().size();
		});
		LOGGER.info("A player who comes back after {} ticks leaves slimes, cobwebs, and has effects: {}", wait, left);
		check(left.matches("2 [1-3] 0"), "there should be two slimes and up to three cobwebs, not " + left);
		context.setScreen(() -> null);
	}
}
