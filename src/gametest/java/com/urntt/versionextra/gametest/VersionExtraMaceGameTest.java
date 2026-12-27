package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.HeldPlaces.display;
import static com.urntt.versionextra.gametest.TestWorld.GROUND;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.enchantment.ExtraEnchantment;
import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.mace.Smash;
import com.urntt.versionextra.wind.SoftFalls;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings.GameType;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Checks the mace and the heavy core: how hard a falling player hits, whom that pushes, and the enchantments. */
final class VersionExtraMaceGameTest implements ClientGameTest {
	private static final BlockPos PLACED = new BlockPos(10, 4, 10);

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraMaceGameTest::checkItem);
		context.runOnServer(VersionExtraMaceGameTest::checkCore);
		context.runOnServer(VersionExtraMaceGameTest::checkDamage);
		context.runOnServer(VersionExtraMaceGameTest::checkAfter);
		checkSounds(context);
		context.runOnServer(VersionExtraMaceGameTest::checkOthers);
		context.runOnServer(VersionExtraMaceGameTest::checkBreach);
		context.runOnServer(server -> checkEnchantments(world(server).rand));
		context.runOnServer(server -> checkTrades());
		checkWind(context);
		checkFall(context);
		checkDust(context);
		checkLooks(context);
		context.leaveWorld();
	}

	private static void checkItem(final MinecraftServer server) {
		checkMade(craft(server, new ItemStack(ExtraBlocks.HEAVY_CORE), null, null, new ItemStack(ExtraItems.BREEZE_ROD)), ExtraItems.MACE, 1);
		ItemStack mace = new ItemStack(ExtraItems.MACE);
		check(mace.getMaxDamage() == 500 && mace.getMaxStackSize() == 1 && mace.getRarity().rarityName.equals("Epic"), "a mace should last 500 hits and be epic");
		check(ExtraItems.MACE.getIsRepairable(mace, new ItemStack(ExtraItems.BREEZE_ROD)) && !ExtraItems.MACE.getIsRepairable(mace, new ItemStack(Items.iron_ingot)),
				"breeze rods should repair it");

		EntityPlayerMP player = player(server);
		WorldServer world = world(server);
		player.inventory.setInventorySlotContents(player.inventory.currentItem, mace);
		StringBuilder results = new StringBuilder();
		for (GameType type : new GameType[] {GameType.CREATIVE, GameType.SURVIVAL}) {
			player.theItemInWorldManager.setGameType(type);
			world.setBlockState(PLACED, Blocks.dirt.getDefaultState(), 2);
			player.theItemInWorldManager.tryHarvestBlock(PLACED);
			results.append(world.isAirBlock(PLACED)).append(' ').append(mace.getItemDamage()).append(' ');
		}
		world.setBlockToAir(PLACED);
		player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
		world.getEntities(EntityItem.class, item -> true).forEach(Entity::setDead);
		LOGGER.info("Whether it breaks blocks in creative and in survival mode, and how much it is used up: {}", results);
		check(results.toString().equals("false 0 true 2 "), "it should break nothing in creative mode, and get used up by 2 in survival mode, not " + results);
	}

	/** Heavy cores are half as wide as a block, and drop without a tool. */
	private static void checkCore(final MinecraftServer server) {
		WorldServer world = world(server);
		world.setBlockState(PLACED, ExtraBlocks.HEAVY_CORE.getDefaultState(), 2);
		String box = String.valueOf(ExtraBlocks.HEAVY_CORE.getCollisionBoundingBox(world, PLACED, world.getBlockState(PLACED)).offset(-10.0, -4.0, -10.0));
		check(box.equals("box[0.25, 0.0, 0.25 -> 0.75, 0.5, 0.75]"), "a heavy core should be half as wide as a block, not " + box);
		check(ExtraBlocks.HEAVY_CORE.getBlockHardness(world, PLACED) == 10.0F && ExtraBlocks.HEAVY_CORE.getExplosionResistance(null) == 1200.0F,
				"it should be as hard as in 26.4.1, not resist " + ExtraBlocks.HEAVY_CORE.getExplosionResistance(null));
		player(server).theItemInWorldManager.tryHarvestBlock(PLACED);
		List<EntityItem> items = world.getEntities(EntityItem.class, Entity::isEntityAlive);
		check(items.size() == 1 && items.get(0).getEntityItem().getItem() == Item.getItemFromBlock(ExtraBlocks.HEAVY_CORE),
				"it should drop itself, not " + items);
		items.forEach(Entity::setDead);
	}

	/** Lets the player hit {@code target} with {@code mace} after falling {@code fall} blocks, and returns how much health that takes. */
	private static float hit(final EntityPlayerMP player, final EntityLivingBase target, final ItemStack mace, final float fall, final boolean isInAir) {
		target.setHealth(target.getMaxHealth());
		target.hurtResistantTime = 0;
		player.inventory.setInventorySlotContents(player.inventory.currentItem, mace);
		player.getAttributeMap().applyAttributeModifiers(mace.getAttributeModifiers());
		player.fallDistance = fall;
		boolean wasOnGround = player.onGround;
		player.onGround = !isInAir;
		player.attackTargetEntityWithCurrentItem(target);
		player.getAttributeMap().removeAttributeModifiers(mace.getAttributeModifiers());
		player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
		player.onGround = wasOnGround;
		return target.getMaxHealth() - target.getHealth();
	}

	private static ItemStack mace(final Enchantment enchantment, final int level) {
		ItemStack mace = new ItemStack(ExtraItems.MACE);
		if (level > 0) {
			mace.addEnchantment(enchantment, level);
		}
		return mace;
	}

	private static <T extends EntityLivingBase> T spawn(final T entity, final double x, final double y, final double z) {
		entity.setPosition(x, y, z);
		entity.worldObj.spawnEntityInWorld(entity);
		return entity;
	}

	private static void checkDamage(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		EntityIronGolem golem = spawn(new EntityIronGolem(world(server)), 8.5, 10.0, 8.5);
		HurtLog log = new HurtLog();
		MinecraftForge.EVENT_BUS.register(log);
		float[][] table = {{0.0F, 0, 6.0F}, {1.5F, 0, 6.0F}, {1.6F, 0, 12.4F}, {3.0F, 0, 18.0F}, {5.0F, 0, 22.0F}, {8.0F, 0, 28.0F}, {20.0F, 0, 40.0F},
				{1.5F, 5, 6.0F}, {3.0F, 1, 19.5F}, {3.0F, 5, 25.5F}, {20.0F, 5, 90.0F}};
		for (float[] row : table) {
			float damage = hit(player, golem, mace(ExtraEnchantment.DENSITY, (int) row[1]), row[0], false);
			LOGGER.info("A mace with Density {} takes {} after a fall of {} blocks", (int) row[1], damage, row[0]);
			check(Math.abs(damage - row[2]) < 1.0E-3, "after " + row[0] + " blocks with density " + (int) row[1] + ", it should take " + row[2] + ", not " + damage);
		}
		float critical = hit(player, golem, mace(null, 0), 3.0F, true);
		check(critical == 27.0F, "a critical hit should raise what the fall adds, too, and not take " + critical);
		player.setCurrentItemOrArmor(Gliding.CHEST_SLOT, new ItemStack(ExtraItems.ELYTRA));
		Gliding.set(player, true);
		float gliding = hit(player, golem, mace(null, 0), 3.0F, false);
		Gliding.set(player, false);
		player.setCurrentItemOrArmor(Gliding.CHEST_SLOT, null);
		check(gliding == 6.0F, "it should add nothing for who glides, but takes " + gliding);
		float sword = hit(player, golem, new ItemStack(Items.iron_sword), 3.0F, false);
		check(sword == 7.0F, "other weapons should stay as they are, and not take " + sword);
		MinecraftForge.EVENT_BUS.unregister(log);
		LOGGER.info("What the hits are called: {}", log.names);
		check(log.names.equals(Arrays.asList("player", "player", "mace_smash", "mace_smash", "mace_smash", "mace_smash", "mace_smash", "player", "mace_smash",
				"mace_smash", "mace_smash", "mace_smash", "player", "player")), "the hits should not be called " + log.names);
		String message = new EntityDamageSource(Smash.DAMAGE, player).getDeathMessage(golem).getUnformattedText();
		check(message.equals("Iron Golem was smashed by " + player.getName()), "the chat should not say " + message);
		golem.setDead();
	}

	/** Such a hit ends the fall, and what follows of it is as short as from here. */
	private static void checkAfter(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		EntityIronGolem golem = spawn(new EntityIronGolem(world(server)), 8.5, 10.0, 8.5);
		ItemStack mace = mace(null, 0);
		SoftFalls.end(player);
		player.motionY = -0.7;
		hit(player, golem, mace, 1.5F, false);
		check(player.fallDistance == 1.5F && player.motionY == -0.7 && !SoftFalls.isActive(player) && mace.getItemDamage() == 1, "a small fall should go on");
		player.setPosition(0.5, GROUND + 6.0, 0.5);
		hit(player, golem, mace, 4.0F, false);
		check(player.fallDistance == 0.0F && player.motionY == 0.01F && SoftFalls.isActive(player) && SoftFalls.height(player) == GROUND + 6.0
				&& mace.getItemDamage() == 2, "the fall should end, not go on with " + player.fallDistance + " " + player.motionY);
		player.setPosition(0.5, GROUND + 8.0, 0.5);
		hit(player, golem, mace, 4.0F, false);
		check(SoftFalls.height(player) == GROUND + 6.0, "who is thrown up again should keep the lower height, not " + SoftFalls.height(player));
		player.setPosition(0.5, GROUND + 1.0, 0.5);
		hit(player, golem, mace, 4.0F, false);
		check(SoftFalls.height(player) == GROUND + 1.0, "but not one above them, " + SoftFalls.height(player));
		SoftFalls.end(player);
		player.getEntityData().removeTag("version-extra:smash_landing");
		player.setPositionAndUpdate(0.5, GROUND, 0.5);
		golem.setDead();
	}

	private static void checkSounds(final ClientGameTestContext context) {
		TestWorld.waitForAnswer(context, 5);
		PlayedSounds.take(context);
		context.runOnServer(server -> {
			EntityIronGolem golem = spawn(new EntityIronGolem(world(server)), 8.5, 10.0, 8.5);
			for (boolean isStanding : new boolean[] {false, true}) {
				golem.onGround = isStanding;
				for (float fall : new float[] {1.0F, 5.0F, 5.1F}) {
					hit(player(server), golem, mace(null, 0), fall, false);
				}
			}
			golem.setDead();
			SoftFalls.end(player(server));
			player(server).getEntityData().removeTag("version-extra:smash_landing");
		});
		TestWorld.waitForAnswer(context, 5);
		String sounds = PlayedSounds.takeNames(context, "item.mace.");
		LOGGER.info("What hits after a fall sound like: {}", sounds);
		check(sounds.equals("smash_air smash_air smash_ground smash_ground_heavy"), "they should not sound like " + sounds);
	}

	/** Others near the target are pushed away from it, the further the nearer they are. */
	private static void checkOthers(final MinecraftServer server) {
		WorldServer world = world(server);
		EntityPlayerMP player = player(server);
		for (float fall : new float[] {5.0F, 5.5F}) {
			float times = fall > 5.0F ? 2.0F : 1.0F;
			EntityIronGolem golem = spawn(new EntityIronGolem(world), 8.5, 10.0, 8.5);
			List<EntityLivingBase> near = new ArrayList<>();
			StringBuilder pushes = new StringBuilder();
			for (double distance : new double[] {1.0, 2.0, 3.4, 3.6}) {
				near.add(spawn(new EntityPig(world), 8.5 + distance, 10.0, 8.5));
			}
			EntityZombie heavy = spawn(new EntityZombie(world), 8.5, 10.0, 9.5);
			heavy.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.5);
			EntityArmorStand stand = spawn(new EntityArmorStand(world), 8.5, 10.0, 7.5);
			EntityArmorStand marker = new EntityArmorStand(world);
			NBTTagCompound tag = new NBTTagCompound();
			marker.writeToNBT(tag);
			tag.setBoolean("Marker", true);
			marker.readFromNBT(tag);
			spawn(marker, 8.5, 10.0, 7.5);
			EntityPig friend = spawn(new EntityPig(world), 7.5, 10.0, 8.5);
			Scoreboard teams = world.getScoreboard();
			teams.createTeam("maces");
			teams.addPlayerToTeam(player.getName(), "maces");
			teams.addPlayerToTeam(friend.getUniqueID().toString(), "maces");
			check(player.isOnSameTeam(friend), "the pig should be on the player's team");

			hit(player, golem, mace(null, 0), fall, false);
			for (EntityLivingBase pig : near) {
				double distance = pig.posX - 8.5;
				double expected = distance < 3.5 ? (3.5 - distance) * 0.7 * times : 0.0;
				pushes.append(String.format(Locale.ROOT, "%.3f ", pig.motionX));
				check(Math.abs(pig.motionX - expected) < 1.0E-5 && Math.abs(pig.motionY - (expected == 0.0 ? 0.0 : 0.7)) < 1.0E-5 && pig.motionZ == 0.0
						&& pig.getHealth() == pig.getMaxHealth(), "a pig " + distance + " away should be pushed by " + expected + ", not " + pig.motionX);
			}
			LOGGER.info("A hit after {} blocks pushes others by {}, who resists by {}, and an armor stand by {}", fall, pushes, heavy.motionZ, stand.motionZ);
			check(Math.abs(heavy.motionZ - 2.5 * 0.7 * times * 0.5) < 1.0E-5, "who resists should be pushed less far, not by " + heavy.motionZ);
			check(Math.abs(stand.motionZ + 2.5 * 0.7 * times) < 1.0E-5 && marker.motionZ == 0.0, "armor stands should be pushed, but not markers");
			check(friend.motionX == 0.0 && player.motionX == 0.0 && player.motionZ == 0.0, "neither the player nor their team should be");
			teams.removeTeam(teams.getTeam("maces"));
			near.addAll(Arrays.asList(golem, heavy, stand, marker, friend));
			near.forEach(Entity::setDead);
		}
		SoftFalls.end(player);
	}

	private static void checkBreach(final MinecraftServer server) {
		WorldServer world = world(server);
		StringBuilder results = new StringBuilder();
		for (int level = 0; level < 5; level++) {
			EntityIronGolem golem = spawn(new EntityIronGolem(world), 8.5, 10.0, 8.5);
			float bare = hit(player(server), golem, mace(ExtraEnchantment.BREACH, level), 0.0F, false);
			wearDiamonds(golem);
			float armored = hit(player(server), golem, mace(ExtraEnchantment.BREACH, level), 0.0F, false);
			golem.setDead();
			results.append(String.format(Locale.ROOT, "%.1f %.1f; ", bare, armored));
		}
		LOGGER.info("What each level of Breach takes, without armor and through diamond armor: {}", results);
		// 1.8.9's armor takes 80 percent.
		check(results.toString().equals("6.0 1.2; 6.0 2.1; 6.0 3.0; 6.0 3.9; 6.0 4.8; "), "the armor should not leave " + results);
	}

	private static void wearDiamonds(final EntityLiving wearer) {
		wearer.setCurrentItemOrArmor(4, new ItemStack(Items.diamond_helmet));
		wearer.setCurrentItemOrArmor(3, new ItemStack(Items.diamond_chestplate));
		wearer.setCurrentItemOrArmor(2, new ItemStack(Items.diamond_leggings));
		wearer.setCurrentItemOrArmor(1, new ItemStack(Items.diamond_boots));
	}

	/** What a table offers for a mace and for books, what books add at an anvil, and what goes together. */
	private static void checkEnchantments(final Random random) {
		TreeSet<String> forMace = new TreeSet<>();
		TreeMap<String, Integer> forBook = new TreeMap<>();
		int rounds = 3000;
		for (int round = 0; round < rounds; round++) {
			int cost = 1 + random.nextInt(30);
			List<EnchantmentData> onMace = EnchantmentHelper.buildEnchantmentList(random, new ItemStack(ExtraItems.MACE), cost);
			List<EnchantmentData> onBook = EnchantmentHelper.buildEnchantmentList(random, new ItemStack(Items.book), cost);
			for (EnchantmentData data : onMace == null ? new ArrayList<EnchantmentData>() : onMace) {
				forMace.add(shortName(data.enchantmentobj) + " " + data.enchantmentLevel);
			}
			check(onMace == null || onMace.stream().noneMatch(data -> data.enchantmentobj == ExtraEnchantment.DENSITY)
					|| onMace.stream().noneMatch(data -> data.enchantmentobj == ExtraEnchantment.BREACH), "a mace should not get density and breach");
			for (EnchantmentData data : onBook == null ? new ArrayList<EnchantmentData>() : onBook) {
				forBook.merge(shortName(data.enchantmentobj), 1, Integer::sum);
			}
		}
		LOGGER.info("What enchanting tables offer for maces: {}, and for books: {}", forMace, forBook);
		check(forMace.containsAll(Arrays.asList("density 1", "density 2", "density 3", "density 4", "breach 1", "breach 2", "breach 3", "durability 1")),
				"a table should offer more for maces than " + forMace);
		check(forMace.stream().allMatch(name -> name.matches("(density|breach|durability|mending|vanishing_curse) \\d")), "but only what fits, not " + forMace);
		check(forBook.containsKey("density") && forBook.containsKey("breach") && !forBook.containsKey("wind_burst") && forBook.containsKey("damage.all")
				&& forBook.get("density") > forBook.get("breach"), "for books, it should offer both, but not wind burst: " + forBook);

		ItemStack mace = new ItemStack(ExtraItems.MACE);
		TreeSet<String> atAnvil = new TreeSet<>();
		for (Enchantment enchantment : Enchantment.enchantmentsBookList) {
			if (enchantment.canApply(mace)) {
				atAnvil.add(shortName(enchantment));
			}
		}
		for (ExtraEnchantment enchantment : ExtraEnchantment.all()) {
			if (enchantment.canApply(mace)) {
				atAnvil.add(shortName(enchantment));
			}
			check(!enchantment.canApply(new ItemStack(Items.diamond_sword)) && !Arrays.asList(Enchantment.enchantmentsBookList).contains(enchantment),
					"swords should not take " + enchantment.getName() + ", nor chests have it");
		}
		atAnvil.removeAll(Arrays.asList("mending", "vanishing_curse"));
		check(atAnvil.toString().equals("[breach, damage.arthropods, damage.undead, density, durability, fire, wind_burst]"), "a mace should not take " + atAnvil);
		StringBuilder together = new StringBuilder();
		for (Enchantment[] pair : new Enchantment[][] {{ExtraEnchantment.DENSITY, ExtraEnchantment.BREACH}, {ExtraEnchantment.DENSITY, Enchantment.smite},
				{Enchantment.baneOfArthropods, ExtraEnchantment.BREACH}, {ExtraEnchantment.DENSITY, ExtraEnchantment.WIND_BURST},
				{ExtraEnchantment.BREACH, Enchantment.fireAspect}, {ExtraEnchantment.DENSITY, ExtraEnchantment.DENSITY}}) {
			together.append(pair[0].canApplyTogether(pair[1]) && pair[1].canApplyTogether(pair[0]) ? 'y' : 'n');
		}
		check(together.toString().equals("nnnyyn"), "what goes together should not be " + together);
	}

	/** The name without what they all start with. */
	private static String shortName(final Enchantment enchantment) {
		return enchantment.getName().substring(enchantment.getName().lastIndexOf(enchantment instanceof ExtraEnchantment ? "version-extra." : "enchantment.")
				+ (enchantment instanceof ExtraEnchantment ? "version-extra." : "enchantment.").length()).replace("version.", "");
	}

	private static void checkTrades() {
		MerchantRecipeList trades = new MerchantRecipeList();
		int rounds = 6000;
		for (int round = 0; round < rounds; round++) {
			new EntityVillager.ListEnchantedBookForEmeralds().modifyMerchantRecipeList(trades, new Random(round));
		}
		Map<String, Integer> books = new TreeMap<>();
		trades.forEach(trade -> EnchantmentHelper.getEnchantments(trade.getItemToSell()).keySet()
				.forEach(id -> books.merge(shortName(Enchantment.getEnchantmentById(id)), 1, Integer::sum)));
		LOGGER.info("What librarians sell: {}", books);
		double each = (double) rounds / books.size();
		check(books.containsKey("density") && books.containsKey("breach") && !books.containsKey("wind_burst") && books.containsKey("damage.all"),
				"librarians should sell density and breach, not " + books);
		check(books.values().stream().allMatch(count -> count > each * 0.6 && count < each * 1.5), "and all of them equally often, not " + books);
	}

	/** How high someone gets who starts with {@code motion}. */
	private static double rise(final double motion) {
		double rise = 0.0;
		for (double step = motion; step > 0.0; step = (step - 0.08) * 0.98F) {
			rise += step;
		}
		return rise;
	}

	/** Wind Burst throws the player up again, and the fall from there does not hurt. */
	private static void checkWind(final ClientGameTestContext context) {
		List<String> results = new ArrayList<>();
		double[] strengths = {0.0, 1.2, 1.75, 2.2};
		for (int level = 0; level < strengths.length; level++) {
			ItemStack mace = mace(ExtraEnchantment.WIND_BURST, level);
			context.runOnServer(server -> player(server).setHealth(20.0F));
			double[] start = {Double.NaN};
			HighestPoint point = HighestPoint.start();
			List<String> heights = TickLog.of(context, 100, server -> player(server).setPositionAndUpdate(0.5, GROUND + 6.0, 0.5), server -> {
				EntityPlayerMP player = player(server);
				if (Double.isNaN(start[0]) && player.posY < GROUND + 3.0) {
					start[0] = player.posY - GROUND;
					EntityPig pig = spawn(new EntityPig(world(server)), 8.5, 10.0, 8.5);
					hit(player, pig, mace, player.fallDistance, false);
					pig.setDead();
					point.reset();
					return "hit";
				}
				return String.valueOf(player.posY - GROUND);
			});
			LOGGER.info("The heights with level {} of Wind Burst: {}", level, heights);
			double rise = Math.max(0.0, point.end() - GROUND - start[0]);
			// The client learns of the hit and of the wind one after the other, so up to three ticks may be in between if it is slow.
			double motion = 0.01;
			double most = level == 0 ? 0.0 : rise(motion + strengths[level]);
			for (int tick = 0; tick < 3; tick++) {
				motion = (motion - 0.08) * 0.98F;
			}
			double least = level == 0 ? 0.0 : rise(motion + strengths[level]);
			float health = context.<Float>computeOnServer(server -> player(server).getHealth());
			results.add(String.format(Locale.ROOT, "%.2f of %.2f to %.2f with %.1f health", rise, least, most, health));
			check(rise > least - 0.1 && rise < most + 0.1, "level " + level + " should throw the player " + least + " to " + most + " up, not " + rise);
			check(heights.get(heights.size() - 1).equals("0.0") && health == 20.0F, "and the player should land unhurt, not with " + health);
			TestWorld.waitForAnswer(context, 5);
		}
		LOGGER.info("How high each level of Wind Burst throws the player: {}", results);
	}

	/** A player who hits something on the way down lands unhurt. */
	private static void checkFall(final ClientGameTestContext context) {
		StringBuilder results = new StringBuilder();
		for (boolean isHitting : new boolean[] {true, false}) {
			context.runOnServer(server -> player(server).setHealth(20.0F));
			boolean[] hasHit = {false};
			List<String> heights = TickLog.of(context, 60, server -> player(server).setPositionAndUpdate(0.5, GROUND + 12.0, 0.5), server -> {
				EntityPlayerMP player = player(server);
				if (isHitting && !hasHit[0] && player.posY < GROUND + 3.0) {
					hasHit[0] = true;
					float fall = player.fallDistance;
					EntityPig pig = spawn(new EntityPig(world(server)), 0.5, GROUND, 2.0);
					hit(player, pig, mace(null, 0), fall, true);
					return player.posY - GROUND + " after " + fall;
				}
				return String.valueOf(player.posY - GROUND);
			});
			results.append(context.<Float>computeOnServer(server -> player(server).getHealth())).append(' ');
			LOGGER.info("The way down {}: {}", isHitting ? "with a hit" : "without one", heights);
			context.runOnServer(server -> {
				world(server).getEntities(EntityPig.class, pig -> true).forEach(Entity::setDead);
				world(server).getEntities(EntityItem.class, item -> true).forEach(Entity::setDead);
				SoftFalls.end(player(server));
			});
		}
		LOGGER.info("Health after a fall of twelve blocks with a hit on the way, and without one: {}", results);
		// Food may already have healed a bit of it.
		check(results.toString().matches("20.0 1[12].0 "), "only the hit should keep the player from harm, not " + results);
		context.runOnServer(server -> player(server).setHealth(20.0F));
	}

	/** Dust rises from the ground around the target, and again where the player lands. */
	private static void checkDust(final ClientGameTestContext context) {
		context.runOnServer(server -> player(server).setPositionAndUpdate(0.5, GROUND, 0.5));
		TestWorld.waitForAnswer(context, 45);
		StringBuilder counts = new StringBuilder();
		context.runOnClient(client -> client.effectRenderer.clearEffects(client.theWorld));
		context.runOnServer(server -> {
			// Golems raise dust themselves.
			EntityCow cow = spawn(new EntityCow(world(server)), 0.5, GROUND, 6.5);
			cow.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(100.0);
			cow.onGround = true;
			player(server).getEntityData().removeTag("version-extra:smash_landing");
			hit(player(server), cow, mace(null, 0), 6.0F, false);
		});
		counts.append(particles(context)).append(' ');
		context.takeScreenshot("version-extra-mace-smash");
		for (int count = 0; count < 2; count++) {
			TestWorld.waitForServer(context, 1);
			context.runOnClient(client -> client.effectRenderer.clearEffects(client.theWorld));
			context.runOnServer(server -> ForgeHooks.onLivingFall(player(server), 2.0F, 1.0F));
			counts.append(particles(context)).append(' ');
		}
		context.runOnServer(server -> world(server).getEntities(EntityCow.class, cow -> true).forEach(Entity::setDead));
		LOGGER.info("How much dust there is after a smash, and after the next two falls: {}", counts);
		check(counts.toString().equals("750 100 0 "), "there should be 750, 100, and none, not " + counts);
	}

	/** The most there are at a time within the next few ticks: they all come together, and none is gone before 4 ticks are over. */
	private static int particles(final ClientGameTestContext context) {
		int most = 0;
		for (int tick = 0; tick < 8; tick++) {
			context.waitTicks(1);
			most = Math.max(most, context.computeOnClient(client -> Integer.parseInt(client.effectRenderer.getStatistics().trim())));
		}
		return most;
	}

	private static void checkLooks(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			player(server).inventory.setInventorySlotContents(0, new ItemStack(ExtraItems.MACE));
			player(server).inventory.setInventorySlotContents(1, new ItemStack(ExtraBlocks.HEAVY_CORE));
			player(server).inventory.setInventorySlotContents(2, new ItemStack(Blocks.stone));
			player(server).setPositionAndRotation(0.5, GROUND, 0.5, 0.0F, 20.0F);
			world(server).setBlockState(new BlockPos(0, 4, 3), ExtraBlocks.HEAVY_CORE.getDefaultState());
			EntityItem item = new EntityItem(world(server), 2.5, GROUND + 0.5, 3.5, new ItemStack(ExtraBlocks.HEAVY_CORE));
			item.setInfinitePickupDelay();
			world(server).spawnEntityInWorld(item);
		});
		for (int slot = 0; slot < 2; slot++) {
			int held = slot;
			context.runOnClient(client -> client.thePlayer.inventory.currentItem = held);
			TestWorld.waitForAnswer(context, 15);
			context.runOnClient(client -> {
				String what = client.thePlayer.getHeldItem().getDisplayName();
				boolean isMace = held == 0;
				HeldPlaces.expectFirstPerson(client, what, isMace ? display(0.0F, -90.0F, 25.0F, 0.0F, 3.0F, 0.8F, 0.9F)
						: display(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F));
				HeldPlaces.expectThirdPerson(client, client.thePlayer, what, isMace ? display(0.0F, -90.0F, 55.0F, 0.0F, 4.0F, 1.0F, 1.0F)
						: display(45.0F, 45.0F, 0.0F, 0.0F, 3.0F, 0.0F, 0.5F));
			});
			for (int view = 0; view < 2; view++) {
				int shown = view;
				context.runOnClient(client -> client.gameSettings.thirdPersonView = shown);
				context.waitTicks(3);
				context.takeScreenshot("version-extra-" + (slot == 0 ? "mace" : "heavy-core") + "-" + view);
			}
			context.runOnClient(client -> client.gameSettings.thirdPersonView = 0);
		}
	}

	/** What everyone is hurt by. */
	public static final class HurtLog {
		private final List<String> names = new ArrayList<>();

		@SubscribeEvent
		public void onHurt(final LivingHurtEvent event) {
			this.names.add(event.source.damageType);
		}
	}
}
