package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.HeldPlaces.display;
import static com.urntt.versionextra.gametest.TestWorld.GROUND;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.arrow.EntitySpectralArrow;
import com.urntt.versionextra.client.item.FrameTime;
import com.urntt.versionextra.crossbow.CrossbowArrow;
import com.urntt.versionextra.crossbow.CrossbowLoad;
import com.urntt.versionextra.crossbow.EntityCrossbowRocket;
import com.urntt.versionextra.crossbow.ItemCrossbow;
import com.urntt.versionextra.enchantment.ExtraEnchantment;
import com.urntt.versionextra.item.ExtraItems;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings.GameType;
import org.lwjgl.util.vector.Matrix4f;

/** Checks crossbows: how they are made, loaded, and shot, what their enchantments do, and how they look. */
final class VersionExtraCrossbowGameTest implements ClientGameTest {
	private static final double HEALTH = 1000.0;
	private static final float SCALE = 0.0625F;
	private static final float PRECISION = 1.0E-4F;
	private static final int ALL_TICKS = 72000;
	/** How far a shot can miss in each direction, for each block that it flies in a tick. */
	private static final double DEVIATION = 0.0172275;
	/** High above the ground, where nothing is in the way. */
	private static final double SKY = 60.0;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraCrossbowGameTest::checkRecipe);
		checkUse(context);
		context.runOnServer(VersionExtraCrossbowGameTest::checkLoading);
		context.runOnServer(VersionExtraCrossbowGameTest::checkAmmunition);
		context.runOnServer(VersionExtraCrossbowGameTest::checkShots);
		context.runOnServer(VersionExtraCrossbowGameTest::checkWear);
		checkSounds(context);
		context.runOnServer(VersionExtraCrossbowGameTest::checkPiercing);
		context.runOnServer(VersionExtraCrossbowGameTest::checkThrownBack);
		context.runOnServer(VersionExtraCrossbowGameTest::checkBlockBehind);
		context.runOnServer(VersionExtraCrossbowGameTest::checkSaved);
		context.runOnServer(VersionExtraCrossbowGameTest::checkRockets);
		context.runOnServer(VersionExtraCrossbowGameTest::checkEnchantments);
		checkOnClient(context);
		checkTooltip(context);
		checkLooks(context);
		context.leaveWorld();
	}

	private static void checkRecipe(final MinecraftServer server) {
		ItemStack stick = new ItemStack(Items.stick);
		ItemStack string = new ItemStack(Items.string);
		checkMade(craft(server, stick, new ItemStack(Items.iron_ingot), stick, string, new ItemStack(Blocks.tripwire_hook), string, null, stick, null),
				ExtraItems.CROSSBOW, 1);
		check(ExtraItems.CROSSBOW.getMaxDamage() == 465 && ExtraItems.CROSSBOW.getItemStackLimit() == 1, "it should last for 465 shots");
	}

	/** Holding the key loads it once, and only the next click shoots. */
	private static void checkUse(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			player.inventory.setInventorySlotContents(0, new ItemStack(ExtraItems.CROSSBOW));
			player.inventory.setInventorySlotContents(9, new ItemStack(Items.arrow, 5));
		});
		context.waitFor("the crossbow in the player's hand", client -> client.thePlayer.getHeldItem() != null);
		context.runOnClient(client -> client.thePlayer.rotationPitch = -90.0F);
		TestWorld.waitForAnswer(context, 10);
		PlayedSounds.take(context);
		context.holdKey(settings -> settings.keyBindUseItem);
		List<String> states = TickLog.of(context, 60, server -> { }, VersionExtraCrossbowGameTest::state);
		int loading = states.indexOf("loaded using 4") - states.indexOf("empty using 5");
		LOGGER.info("While the key is held, the crossbow is loaded after {} ticks: {}", loading, new TreeSet<>(states));
		// The game counts the ticks that the client tells of, which may come later than the server's own.
		check(loading >= 24 && loading <= 40 && states.get(59).equals("loaded using 4"), "it should be loaded after 25 ticks and stay so, not " + states);
		boolean isUsing = context.computeOnClient(client -> client.thePlayer.isUsingItem() && ItemCrossbow.isLoaded(client.thePlayer.getHeldItem()));
		check(isUsing, "the client should see it loaded, and still use it");
		context.releaseKey(settings -> settings.keyBindUseItem);
		TestWorld.waitForAnswer(context, 5);
		String heard = PlayedSounds.takeNames(context, "item.crossbow.");
		check(heard.equals("loading_start loading_middle loading_end"), "it should sound like loading, not \"" + heard + "\"");
		check(context.<String>computeOnServer(VersionExtraCrossbowGameTest::state).equals("loaded - 4"), "it should stay loaded");
		context.holdKey(settings -> settings.keyBindUseItem);
		context.waitTicks(1);
		context.releaseKey(settings -> settings.keyBindUseItem);
		TestWorld.waitForAnswer(context, 5);
		String state = context.computeOnServer(server -> state(server) + " " + player(server).getHeldItem().getItemDamage() + " " + take(server).size());
		check(state.equals("empty - 4 1 1"), "a click should shoot the arrow, not leave it " + state);
		heard = PlayedSounds.takeNames(context, "item.crossbow.");
		check(heard.equals("shoot"), "the shot should be heard, not \"" + heard + "\"");
		context.runOnServer(server -> player(server).inventory.clear());
		context.runOnClient(client -> client.thePlayer.rotationPitch = 0.0F);
		TestWorld.waitForAnswer(context, 5);
	}

	private static String state(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		ItemStack arrows = player.inventory.getStackInSlot(9);
		return (ItemCrossbow.isLoaded(player.inventory.getStackInSlot(0)) ? "loaded " : "empty ") + (player.isUsingItem() ? "using " : "- ")
				+ (arrows == null ? 0 : arrows.stackSize);
	}

	private static ItemStack crossbow(final Object... enchantments) {
		ItemStack crossbow = new ItemStack(ExtraItems.CROSSBOW);
		for (int index = 0; index < enchantments.length; index += 2) {
			crossbow.addEnchantment((Enchantment) enchantments[index], (int) enchantments[index + 1]);
		}
		return crossbow;
	}

	/** Uses {@code crossbow} until {@code ticks} are over, and lets go. */
	private static void load(final EntityPlayerMP player, final ItemStack crossbow, final int ticks) {
		player.inventory.setInventorySlotContents(player.inventory.currentItem, crossbow);
		crossbow.useItemRightClick(player.worldObj, player);
		if (!player.isUsingItem()) {
			return;
		}
		for (int tick = 0; tick < ticks; tick++) {
			crossbow.getItem().onUsingTick(crossbow, player, ALL_TICKS - tick);
		}
		crossbow.getItem().onPlayerStoppedUsing(crossbow, player.worldObj, player, ALL_TICKS - ticks);
		player.clearItemInUse();
	}

	/** Each level of Quick Charge saves a quarter of a second. */
	private static void checkLoading(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		player.inventory.setInventorySlotContents(9, new ItemStack(Items.arrow, 64));
		List<Integer> needed = new ArrayList<>();
		for (int level = 0; level <= 5; level++) {
			int ticks = 0;
			ItemStack crossbow;
			do {
				check(++ticks < 40, "level " + level + " should be loaded at some time");
				crossbow = level == 0 ? crossbow() : crossbow(ExtraEnchantment.QUICK_CHARGE, level);
				load(player, crossbow, ticks);
			} while (!ItemCrossbow.isLoaded(crossbow));
			needed.add(ticks);
		}
		player.inventory.clear();
		LOGGER.info("How long loading takes with each level of Quick Charge: {}", needed);
		check(needed.equals(Arrays.asList(25, 20, 15, 10, 5, 1)), "loading should not take " + needed);
	}

	private static void checkAmmunition(final MinecraftServer server) {
		StringBuilder found = new StringBuilder();
		found.append(ammunition(server, GameType.SURVIVAL, 0, Items.arrow, ExtraItems.SPECTRAL_ARROW)).append("; ");
		found.append(ammunition(server, GameType.SURVIVAL, 0, ExtraItems.SPECTRAL_ARROW, Items.arrow)).append("; ");
		found.append(ammunition(server, GameType.SURVIVAL, 1, Items.arrow, null)).append("; ");
		found.append(ammunition(server, GameType.SURVIVAL, 0, Items.fireworks, null)).append("; ");
		found.append(ammunition(server, GameType.SURVIVAL, 0, null, null)).append("; ");
		found.append(ammunition(server, GameType.CREATIVE, 0, ExtraItems.SPECTRAL_ARROW, null)).append("; ");
		found.append(ammunition(server, GameType.CREATIVE, 1, null, null));
		LOGGER.info("What crossbows load, whether that is free, and what is left: {}", found);
		check(found.toString().equals("arrow, 1 2; spectral, 1 2; arrow arrow* arrow*, 1 0; no, 2 0; no, 0 0; spectral*, 2 0; arrow* arrow* arrow*, 0 0"),
				"crossbows should not load " + found);
	}

	private static String ammunition(final MinecraftServer server, final GameType mode, final int multishot, final Item first, final Item second) {
		EntityPlayerMP player = player(server);
		player.theItemInWorldManager.setGameType(mode);
		player.inventory.setInventorySlotContents(5, first == null ? null : new ItemStack(first, 2));
		player.inventory.setInventorySlotContents(9, second == null ? null : new ItemStack(second, 2));
		ItemStack crossbow = multishot == 0 ? crossbow() : crossbow(ExtraEnchantment.MULTISHOT, multishot);
		load(player, crossbow, 25);
		String loaded = CrossbowLoad.of(crossbow).stream().map(projectile -> (projectile.stack.getItem() == ExtraItems.SPECTRAL_ARROW ? "spectral" : "arrow")
				+ (projectile.isFree ? "*" : "")).collect(Collectors.joining(" "));
		String left = left(player, 5) + " " + left(player, 9);
		player.inventory.clear();
		player.theItemInWorldManager.setGameType(GameType.SURVIVAL);
		return (loaded.isEmpty() ? "no" : loaded) + ", " + left;
	}

	private static int left(final EntityPlayerMP player, final int slot) {
		ItemStack stack = player.inventory.getStackInSlot(slot);
		return stack == null ? 0 : stack.stackSize;
	}

	/** Puts {@code projectiles} into {@code crossbow} as a world keeps them. */
	private static ItemStack loaded(final ItemStack crossbow, final ItemStack... projectiles) {
		NBTTagList list = new NBTTagList();
		for (ItemStack projectile : projectiles) {
			list.appendTag(projectile.writeToNBT(new NBTTagCompound()));
		}
		crossbow.setTagInfo("ChargedProjectiles", list);
		return crossbow;
	}

	/** Lets {@code player} shoot, and takes everything that flies then out of the world. */
	private static List<Entity> shoot(final EntityPlayerMP player, final ItemStack crossbow) {
		player.inventory.setInventorySlotContents(player.inventory.currentItem, crossbow);
		player.theItemInWorldManager.tryUseItem(player, player.worldObj, crossbow);
		return take(player.mcServer);
	}

	private static List<Entity> take(final MinecraftServer server) {
		List<Entity> flying = world(server).loadedEntityList.stream()
				.filter(entity -> (entity instanceof EntityArrow || entity instanceof EntityCrossbowRocket) && entity.isEntityAlive()).collect(Collectors.toList());
		flying.forEach(Entity::setDead);
		return flying;
	}

	private static ItemStack rocket(final int stars) {
		ItemStack rocket = new ItemStack(Items.fireworks);
		NBTTagList explosions = new NBTTagList();
		for (int star = 0; star < stars; star++) {
			explosions.appendTag(new NBTTagCompound());
		}
		NBTTagCompound fireworks = new NBTTagCompound();
		fireworks.setByte("Flight", (byte) 1);
		fireworks.setTag("Explosions", explosions);
		rocket.setTagInfo("Fireworks", fireworks);
		return rocket;
	}

	/** Where shots start and how fast they are; the second one goes 10 degrees to the right as the player sees it, the third to the left. */
	private static void checkShots(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		ItemStack arrow = new ItemStack(Items.arrow);
		for (float[] look : new float[][] {{0.0F, 0.0F}, {70.0F, 35.0F}, {-160.0F, -80.0F}, {90.0F, 90.0F}}) {
			player.rotationYaw = look[0];
			player.rotationPitch = look[1];
			List<Entity> arrows = shoot(player, loaded(crossbow(), arrow, new ItemStack(ExtraItems.SPECTRAL_ARROW), arrow));
			List<Entity> mixed = shoot(player, loaded(crossbow(), rocket(0), arrow));
			check(arrows.size() == 3 && mixed.size() == 2 && arrows.get(1) instanceof EntitySpectralArrow && mixed.get(0) instanceof EntityCrossbowRocket,
					"it should shoot what was loaded, not " + arrows + " and " + mixed);
			for (int index = 0; index < arrows.size(); index++) {
				checkShot(player, arrows.get(index), look, new double[] {0.0, 10.0, -10.0}[index], 3.15, 0.1);
				EntityArrow shot = (EntityArrow) arrows.get(index);
				check(shot.getIsCritical() && shot.canBePickedUp == 1 && shot.shootingEntity == player && shot.getDamage() == 2.0, "every arrow should be a"
						+ " critical one of the player's");
			}
			checkShot(player, mixed.get(0), look, 0.0, 1.6, 0.15);
			checkShot(player, mixed.get(1), look, 10.0, 1.6, 0.1);
		}
		player.rotationYaw = 0.0F;
		player.rotationPitch = 0.0F;
		player.inventory.setInventorySlotContents(9, new ItemStack(Items.arrow));
		ItemStack multishot = crossbow(ExtraEnchantment.MULTISHOT, 1);
		load(player, multishot, 25);
		String pickup = shoot(player, multishot).stream().map(shot -> String.valueOf(((EntityArrow) shot).canBePickedUp)).collect(Collectors.joining(" "));
		check(pickup.equals("1 2 2"), "only one arrow of a multishot should come back, not " + pickup);
		EntityArrow strong = (EntityArrow) shoot(player, loaded(crossbow(Enchantment.power, 5, Enchantment.punch, 2, Enchantment.flame, 1), arrow)).get(0);
		check(strong.getDamage() == 5.0 && (int) Internals.get(strong, EntityArrow.class, "knockbackStrength") == 2 && strong.isBurning(),
				"those of bows should work, too, if a command gives them");
		check(shoot(player, crossbow()).isEmpty(), "an empty one should shoot nothing");
		player.inventory.clear();
	}

	private static void checkShot(final EntityPlayerMP player, final Entity shot, final float[] look, final double angle, final double speed,
			final double drop) {
		check(shot.posX == player.posX && Math.abs(shot.posY - (player.posY + player.getEyeHeight() - drop)) < 1.0E-6 && shot.posZ == player.posZ,
				"it should start " + drop + " below the eyes, not at " + shot.getPositionVector());
		// Right of the player is where they would look after turning by 90 degrees, whichever way is up.
		double right = Math.toRadians(look[0] + 90.0F);
		Vec3 view = new Vec3(-Math.sin(Math.toRadians(look[0])) * Math.cos(Math.toRadians(look[1])), -Math.sin(Math.toRadians(look[1])),
				Math.cos(Math.toRadians(look[0])) * Math.cos(Math.toRadians(look[1])));
		double along = Math.cos(Math.toRadians(angle)) * speed;
		double sideways = Math.sin(Math.toRadians(angle)) * speed;
		double[] missed = {shot.motionX - view.xCoord * along + Math.sin(right) * sideways, shot.motionY - view.yCoord * along,
				shot.motionZ - view.zCoord * along - Math.cos(right) * sideways};
		check(Arrays.stream(missed).allMatch(miss -> Math.abs(miss) <= DEVIATION * speed + 1.0E-3), "with yaw " + look[0] + " and pitch " + look[1]
				+ ", it should go " + angle + " degrees to the right at " + speed + ", but misses that by " + Arrays.toString(missed));
	}

	/** Each arrow wears it by 1 and each rocket by 3, until it breaks. */
	private static void checkWear(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		ItemStack arrow = new ItemStack(Items.arrow);
		ItemStack worn = loaded(crossbow(), arrow, rocket(0), arrow);
		shoot(player, worn);
		check(worn.getItemDamage() == 5 && !ItemCrossbow.isLoaded(worn), "it should be worn by 5, not " + worn.getItemDamage());
		ItemStack last = loaded(crossbow(), arrow, arrow, arrow);
		last.setItemDamage(464);
		int shots = shoot(player, last).size();
		check(shots == 2 && player.getHeldItem() == null, "it should break after 2 shots, not " + shots);
		player.inventory.clear();
	}

	/** Loading can be heard after a fifth, a half, and all of the time. Quick Charge has sounds of its own; more than one shot can be heard. */
	private static void checkSounds(final ClientGameTestContext context) {
		TestWorld.waitForAnswer(context, 3);
		PlayedSounds.take(context);
		List<String> parts = new ArrayList<>();
		for (int ticks : new int[] {4, 5, 12, 13, 24, 25}) {
			context.runOnServer(server -> {
				player(server).inventory.setInventorySlotContents(9, new ItemStack(Items.arrow, 64));
				load(player(server), crossbow(), ticks);
			});
			TestWorld.waitForAnswer(context, 3);
			parts.add(PlayedSounds.takeNames(context, "item.crossbow.").replace("loading_", ""));
		}
		LOGGER.info("What is heard of loading that takes 4, 5, 12, 13, 24, and 25 ticks: {}", parts);
		check(parts.equals(Arrays.asList("", "start", "start", "start middle", "start middle", "start middle end")), "the sounds should not come as in " + parts);
		StringBuilder all = new StringBuilder();
		for (int level = 1; level <= 3; level++) {
			int quick = level;
			context.runOnServer(server -> {
				player(server).inventory.setInventorySlotContents(9, new ItemStack(Items.arrow, 64));
				load(player(server), crossbow(ExtraEnchantment.QUICK_CHARGE, quick), 25);
			});
			TestWorld.waitForAnswer(context, 3);
			all.append(PlayedSounds.takeNames(context, "item.crossbow.")).append("; ");
		}
		context.runOnServer(server -> {
			shoot(player(server), loaded(crossbow(), new ItemStack(Items.arrow), new ItemStack(Items.arrow)));
			player(server).inventory.clear();
		});
		TestWorld.waitForAnswer(context, 3);
		all.append(PlayedSounds.takeNames(context, "item.crossbow."));
		LOGGER.info("What Quick Charge and two shots sound like: {}", all);
		check(all.toString().equals("quick_charge_1 loading_end; quick_charge_2 loading_end; quick_charge_3 loading_end; shoot shoot"),
				"it should not sound like " + all);
	}

	private static EntityPig pig(final MinecraftServer server, final double z) {
		EntityPig pig = new EntityPig(world(server));
		pig.setPosition(0.5, SKY - 0.4, z);
		pig.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(HEALTH);
		pig.setHealth((float) HEALTH);
		world(server).spawnEntityInWorld(pig);
		return pig;
	}

	private static EntityArrow arrow(final MinecraftServer server, final int piercing, final double speed) {
		WorldServer world = world(server);
		EntityArrow arrow = new EntityArrow(world, 0.5, SKY, 0.5);
		arrow.motionZ = speed;
		((CrossbowArrow) arrow).versionextra$shootFromCrossbow(piercing);
		world.spawnEntityInWorld(arrow);
		return arrow;
	}

	private static int hurt(final EntityLivingBase entity) {
		return Math.round(entity.getMaxHealth() - entity.getHealth());
	}

	/** Each level lets an arrow hurt one more, and the next one stops it. All in one tick if they are that close. */
	private static void checkPiercing(final MinecraftServer server) {
		List<String> results = new ArrayList<>();
		for (int level = 0; level <= 4; level++) {
			List<EntityPig> pigs = new ArrayList<>();
			for (int index = 0; index < 6; index++) {
				pigs.add(pig(server, 2.0 + index));
			}
			EntityArrow arrow = arrow(server, level, 8.0);
			int ticks = 0;
			while (arrow.isEntityAlive() && ticks++ < 10) {
				arrow.onUpdate();
			}
			String hurt = pigs.stream().map(pig -> String.valueOf(hurt(pig))).collect(Collectors.joining(" "));
			int stuck = pigs.stream().mapToInt(EntityLivingBase::getArrowCountInEntity).sum();
			results.add(hurt + ", " + stuck + " stuck, " + ticks);
			pigs.forEach(Entity::setDead);
			arrow.setDead();
		}
		LOGGER.info("What each level of Piercing does to six pigs in a row, how many arrows stick in them, and for how many ticks they fly: {}", results);
		check(results.equals(Arrays.asList("16 0 0 0 0 0, 1 stuck, 1", "16 16 0 0 0 0, 0 stuck, 1", "16 16 16 0 0 0, 0 stuck, 1", "16 16 16 16 0 0, 0 stuck, 1",
				"16 16 16 16 16 0, 0 stuck, 1")), "the levels should not do " + results);
		EntityPig pig = pig(server, 2.0);
		EntityArrow arrow = arrow(server, 1, 2.0);
		arrow.setFire(100);
		arrow.setKnockbackStrength(2);
		for (int tick = 0; tick < 5; tick++) {
			arrow.onUpdate();
		}
		LOGGER.info("An arrow with Punch II pushes a pig with {}", pig.motionZ);
		check(arrow.isEntityAlive() && arrow.motionZ > 1.8 && hurt(pig) == 4 && pig.isBurning() && Math.abs(pig.motionZ - 1.6) < 0.05, "an arrow should fly on after it set a pig on"
				+ " fire and pushed it, and hurt it once: " + arrow.motionZ + " " + hurt(pig) + " " + pig.motionZ);
		pig.setDead();
		arrow.setDead();
	}

	/** Whoever was just hurt as much is not hurt again, and throws the arrow back. */
	private static void checkThrownBack(final MinecraftServer server) {
		EntityPig pig = pig(server, 3.5);
		arrow(server, 0, 4.0).onUpdate();
		EntityArrow arrow = arrow(server, 3, 4.0);
		pig.extinguish();
		arrow.setFire(100);
		arrow.onUpdate();
		LOGGER.info("An arrow that does not hurt is at {} and flies at {} {}", arrow.posZ, arrow.motionY, arrow.motionZ);
		check(arrow.isEntityAlive() && Math.abs(arrow.posZ - 2.75) < 0.01 && Math.abs(arrow.motionZ + 0.396) < 1.0E-3 && Math.abs(arrow.motionY + 0.05) < 1.0E-3
				&& !pig.isBurning(), "it should fall back from the pig without burning it");
		pig.setDead();
		take(server);
	}

	/** An arrow that goes through someone still sticks in the block behind, and then hits as any other when it falls. */
	private static void checkBlockBehind(final MinecraftServer server) {
		BlockPos wall = new BlockPos(0, (int) SKY, 5);
		world(server).setBlockState(wall, Blocks.stone.getDefaultState());
		EntityPig pig = pig(server, 3.0);
		EntityArrow arrow = arrow(server, 2, 6.0);
		arrow.setIsCritical(true);
		check(((CrossbowArrow) arrow).versionextra$piercing() == 2, "whether it is critical should not change how much it pierces");
		arrow.onUpdate();
		boolean isStuck = (boolean) Internals.get(arrow, EntityArrow.class, "inGround");
		check(hurt(pig) >= 12 && isStuck && Math.abs(arrow.posZ - 4.95) < 0.01 && ((CrossbowArrow) arrow).versionextra$piercing() == 0 && !arrow.getIsCritical(),
				"it should stick in the wall behind the pig, not at " + arrow.posZ);
		pig.setDead();
		arrow.setDead();
		world(server).setBlockToAir(wall);
	}

	private static void checkSaved(final MinecraftServer server) {
		NBTTagCompound saved = new NBTTagCompound();
		EntityArrow arrow = arrow(server, 3, 1.0);
		arrow.writeToNBT(saved);
		arrow.setDead();
		check(saved.getByte("PierceLevel") == 3 && saved.getBoolean("ShotFromCrossbow"), "a world should keep it as the newer game does: " + saved);
		EntityArrow read = new EntityArrow(world(server));
		read.readFromNBT(saved);
		NBTTagCompound again = new NBTTagCompound();
		read.writeToNBT(again);
		check(((CrossbowArrow) read).versionextra$piercing() == 3 && again.getBoolean("ShotFromCrossbow"), "it should be read again");
	}

	/** A rocket flies straight on, and hurts whoever is near once it hits someone, or a block if it has stars, or after its time. */
	private static void checkRockets(final MinecraftServer server) {
		List<String> results = new ArrayList<>();
		WorldServer world = world(server);
		BlockPos wall = new BlockPos(0, (int) SKY, 12);
		for (int stars : new int[] {0, 1, 3}) {
			EntityPig pig = pig(server, 8.0);
			results.add(stars + " at a pig: " + fly(server, stars, 0.0) + " " + hurt(pig));
			pig.setDead();
		}
		world.setBlockState(wall, Blocks.stone.getDefaultState());
		world.setBlockState(wall.down(), Blocks.stone.getDefaultState());
		for (int stars : new int[] {0, 2}) {
			results.add(stars + " at a wall: " + fly(server, stars, 0.0));
		}
		world.setBlockToAir(wall);
		world.setBlockToAir(wall.down());
		results.add("rising: " + fly(server, 0, 0.3));
		LOGGER.info("How far rockets fly out of a crossbow, and what that does: {}", results);
		check(results.subList(0, 5).equals(Arrays.asList("0 at a pig: 8.5 60.0 0", "1 at a pig: 8.5 60.0 7", "3 at a pig: 8.5 60.0 10",
				"0 at a wall: 11.9 60.0", "2 at a wall: 11.9 60.0")), "rockets should not do " + results);
		String[] end = results.get(5).split(" ");
		double ticks = (Double.parseDouble(end[1]) - 0.5) / 1.6;
		check(ticks > 19.9 && ticks < 32.1 && Math.abs(Double.parseDouble(end[2]) - SKY - ticks * 0.3) < 0.1, "a rocket should fly straight on for 20 to 31 ticks,"
				+ " not " + ticks);
		NBTTagCompound saved = new NBTTagCompound();
		new EntityCrossbowRocket(world).writeToNBT(saved);
		new EntityCrossbowRocket(world).readFromNBT(saved);
	}

	/** Lets one fly to its end, and answers with where that is. */
	private static String fly(final MinecraftServer server, final int stars, final double up) {
		EntityPlayerMP player = player(server);
		EntityCrossbowRocket rocket = (EntityCrossbowRocket) shoot(player, loaded(crossbow(), rocket(stars))).get(0);
		rocket.isDead = false;
		rocket.setPosition(0.5, SKY, 0.5);
		rocket.setVelocity(0.0, up, 1.6);
		for (int tick = 0; tick < 60 && rocket.isEntityAlive(); tick++) {
			rocket.ticksExisted++;
			rocket.onUpdate();
		}
		check(!rocket.isEntityAlive(), "the rocket should explode");
		return String.format(Locale.ROOT, "%.1f %.1f", rocket.posZ, rocket.posY);
	}

	/** What tables and anvils have for it, and what goes together. */
	private static void checkEnchantments(final MinecraftServer server) {
		TreeMap<String, Integer> found = new TreeMap<>();
		for (int round = 0; round < 3000; round++) {
			List<EnchantmentData> list = EnchantmentHelper.buildEnchantmentList(world(server).rand, new ItemStack(ExtraItems.CROSSBOW), 1 + round % 30);
			List<EnchantmentData> all = list == null ? new ArrayList<>() : list;
			all.forEach(data -> found.merge(name(data.enchantmentobj) + data.enchantmentLevel, 1, Integer::sum));
			check(all.stream().filter(data -> data.enchantmentobj == ExtraEnchantment.MULTISHOT || data.enchantmentobj == ExtraEnchantment.PIERCING).count() <= 1,
					"no table should give both multishot and piercing");
		}
		LOGGER.info("What enchanting tables offer for crossbows: {}", found);
		check(found.keySet().containsAll(Arrays.asList("multishot1", "quick_charge1", "quick_charge2", "piercing1", "piercing2", "piercing3", "durability1"))
				&& found.keySet().stream().allMatch(name -> name.matches("(multishot|quick_charge|piercing|durability|mending|vanishing_curse)\\d")),
				"it should not offer " + found);
		StringBuilder numbers = new StringBuilder();
		for (ExtraEnchantment enchantment : new ExtraEnchantment[] {ExtraEnchantment.MULTISHOT, ExtraEnchantment.QUICK_CHARGE, ExtraEnchantment.PIERCING}) {
			int most = enchantment.getMaxLevel();
			numbers.append(most).append(' ').append(enchantment.getMinEnchantability(1)).append(' ').append(enchantment.getMinEnchantability(most)).append(' ')
					.append(enchantment.getMaxEnchantability(1)).append(' ').append(enchantment.getMaxEnchantability(most)).append("; ");
			check(!enchantment.canApply(new ItemStack(Items.bow)) && enchantment.canApply(new ItemStack(ExtraItems.CROSSBOW)), "only crossbows should take it");
		}
		check(numbers.toString().equals("1 20 20 50 50; 3 12 52 50 50; 4 1 31 50 50; "), "the levels and costs should not be " + numbers);
		check(!ExtraEnchantment.MULTISHOT.canApplyTogether(ExtraEnchantment.PIERCING) && !ExtraEnchantment.PIERCING.canApplyTogether(ExtraEnchantment.MULTISHOT)
				&& ExtraEnchantment.PIERCING.canApplyTogether(ExtraEnchantment.QUICK_CHARGE), "only multishot and piercing should exclude each other");
	}

	private static String name(final Enchantment enchantment) {
		return enchantment.getName().replace("enchantment.", "").replace("version-extra.", "");
	}

	/** Clients let a piercing arrow fly on, and see rockets lie on their side. */
	private static void checkOnClient(final ClientGameTestContext context) {
		int[] ids = context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			player.rotationPitch = -40.0F;
			player.inventory.setInventorySlotContents(0, loaded(crossbow(ExtraEnchantment.PIERCING, 4), new ItemStack(Items.arrow), rocket(1)));
			player.theItemInWorldManager.tryUseItem(player, player.worldObj, player.getHeldItem());
			int[] shot = player.worldObj.loadedEntityList.stream().filter(entity -> entity instanceof EntityArrow || entity instanceof EntityCrossbowRocket)
					.filter(Entity::isEntityAlive).mapToInt(Entity::getEntityId).toArray();
			player.rotationPitch = 0.0F;
			player.inventory.clear();
			return shot;
		});
		check(ids.length == 2, "two things should fly");
		context.waitFor("both", client -> client.theWorld.getEntityByID(ids[0]) != null && client.theWorld.getEntityByID(ids[1]) != null);
		context.runOnClient(client -> {
			EntityArrow arrow = (EntityArrow) client.theWorld.getEntityByID(ids[0]);
			check(((CrossbowArrow) arrow).versionextra$piercing() == 4 && arrow.getIsCritical(), "the client should know how much the arrow pierces");
			EntityCrossbowRocket rocket = (EntityCrossbowRocket) client.theWorld.getEntityByID(ids[1]);
			check(rocket.getThrower() == client.thePlayer && rocket.getName().equals("Firework Rocket"), "and whose the rocket is");
			float yaw = client.getRenderManager().playerViewY;
			float pitch = client.getRenderManager().playerViewX;
			Matrix4f drawn = HeldPlaces.only(DrawnItems.of(() -> client.getRenderManager().doRenderEntity(rocket, 0.0, 0.0, 0.0, 0.0F, 1.0F, false))).place;
			HeldPlaces.expect("the rocket", drawn, ModelView.of(() -> {
				GlStateManager.scale(0.5F, 0.5F, 0.5F);
				GlStateManager.rotate(-yaw, 0.0F, 1.0F, 0.0F);
				GlStateManager.rotate(pitch, 1.0F, 0.0F, 0.0F);
				// Upside down and then on its back is the same as what the newer game does.
				GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
				GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
			}));
		});
		context.runOnServer(VersionExtraCrossbowGameTest::take);
		TestWorld.waitForAnswer(context, 3);
	}

	private static void checkTooltip(final ClientGameTestContext context) {
		List<String> lines = context.computeOnClient(client -> {
			ItemStack arrow = new ItemStack(Items.arrow);
			ItemStack named = rocket(0).setStackDisplayName("Up");
			return loaded(crossbow(), arrow, arrow, named).getTooltip(client.thePlayer, false);
		});
		LOGGER.info("What a loaded crossbow tells: {}", lines);
		List<String> plain = lines.stream().map(EnumChatFormatting::getTextWithoutFormattingCodes).collect(Collectors.toList());
		check(plain.equals(Arrays.asList("Crossbow", "Projectile: 2 x Arrow", "Projectile: [Up]", "  Flight Duration: 1")), "it should not tell " + plain);
	}

	private static void checkLooks(final ClientGameTestContext context) {
		context.runOnServer(server -> player(server).setPositionAndRotation(0.5, GROUND, 0.5, 0.0F, 20.0F));
		show(context, crossbow(), 0);
		checkModel(context, "crossbow");
		context.runOnClient(client -> {
			HeldPlaces.expectFirstPerson(client, "an empty crossbow", own());
			HeldPlaces.expectThirdPerson(client, client.thePlayer, "an empty crossbow", others());
			checkArms(client, new float[] {-0.31415927F, 0.0F, 0.0F, 0.0F});
		});
		for (int[] step : new int[][] {{1, 0}, {14, 0}, {15, 1}, {24, 1}, {25, 2}, {60, 2}}) {
			context.runOnClient(client -> checkPulled(client, step[0], "crossbow_pulling_" + step[1]));
		}
		context.runOnClient(client -> Minecraft.getMinecraft().thePlayer.clearItemInUse());
		show(context, loaded(crossbow(), new ItemStack(Items.arrow)), 0);
		checkModel(context, "crossbow_arrow");
		context.runOnClient(client -> {
			HeldPlaces.expectFirstPerson(client, "a loaded crossbow", ModelView.multiply(ModelView.of(() -> {
				GlStateManager.translate(-0.641864F, 0.0F, 0.0F);
				GlStateManager.rotate(10.0F, 0.0F, 1.0F, 0.0F);
			}), own()));
			HeldPlaces.expectThirdPerson(client, client.thePlayer, "a loaded crossbow", others());
			// 0.5 and 0.25 are where the head looks.
			float level = (float) (-Math.PI / 2.0);
			checkArms(client, new float[] {level + 0.35F, 0.2F, -1.25F, 1.1F});
			client.thePlayer.isSwingInProgress = true;
			checkArms(client, new float[] {-0.31415927F, 0.0F, 0.0F, 0.0F});
			client.thePlayer.isSwingInProgress = false;
		});
		for (int view = 0; view < 3; view++) {
			int shown = view;
			context.runOnClient(client -> client.gameSettings.thirdPersonView = shown);
			context.waitTicks(3);
			context.takeScreenshot("version-extra-crossbow-" + view);
		}
		show(context, loaded(crossbow(), new ItemStack(Items.arrow), rocket(0)), 0);
		checkModel(context, "crossbow_firework");
		show(context, crossbow(), 0);
		context.runOnServer(server -> player(server).inventory.setInventorySlotContents(9, new ItemStack(Items.arrow)));
		context.holdKey(settings -> settings.keyBindUseItem);
		context.waitTicks(16);
		context.takeScreenshot("version-extra-crossbow-loading-2");
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 0);
		context.waitTicks(2);
		context.takeScreenshot("version-extra-crossbow-loading-0");
		context.releaseKey(settings -> settings.keyBindUseItem);
	}

	private static Matrix4f own() {
		return display(-90.0F, 0.0F, -55.0F, 1.13F, 3.2F, 1.13F, 0.68F);
	}

	private static Matrix4f others() {
		return display(-90.0F, 0.0F, -60.0F, 2.0F, 0.1F, -3.0F, 0.9F);
	}

	private static void show(final ClientGameTestContext context, final ItemStack stack, final int slot) {
		context.runOnServer(server -> player(server).inventory.setInventorySlotContents(slot, stack));
		TestWorld.waitForAnswer(context, 15);
	}

	/** Which picture it has in the interface and in hands. */
	private static void checkModel(final ClientGameTestContext context, final String expected) {
		String shown = context.computeOnClient(client -> picture(client, client.thePlayer.getHeldItem()));
		check(shown.equals(expected), "it should look like " + expected + ", not " + shown);
	}

	private static String picture(final Minecraft client, final ItemStack stack) {
		return client.getRenderItem().getItemModelMesher().getItemModel(stack).getParticleTexture().getIconName().replace("version-extra:item/", "")
				.replace("_standby", "");
	}

	/** {@code FirstPersonHandsAndItemsRenderer} and {@code AnimationUtils.animateCrossbowCharge} after {@code ticks}. */
	private static void checkPulled(final Minecraft client, final int ticks, final String model) {
		AbstractClientPlayer player = client.thePlayer;
		player.clearItemInUse();
		player.setItemInUse(player.getHeldItem(), ALL_TICKS - ticks);
		String shown = picture(client, player.getHeldItem());
		check(shown.equals(model), "after " + ticks + " ticks, it should look like " + model + ", not " + shown);
		float held = ticks + FrameTime.partialTicks() - 1.0F;
		float power = Math.min(held / 25.0F, 1.0F);
		HeldPlaces.expectFirstPerson(client, "a crossbow after " + ticks + " ticks", ModelView.multiply(ModelView.of(() -> {
			GlStateManager.translate(-0.4785682F, -0.094387F, 0.05731531F);
			GlStateManager.rotate(-11.935F, 1.0F, 0.0F, 0.0F);
			GlStateManager.rotate(65.3F, 0.0F, 1.0F, 0.0F);
			GlStateManager.rotate(-9.785F, 0.0F, 0.0F, 1.0F);
			GlStateManager.translate(0.0F, power > 0.1F ? MathHelper.sin((held - 0.1F) * 1.3F) * (power - 0.1F) * 0.004F : 0.0F, power * 0.04F);
			GlStateManager.scale(1.0F, 1.0F, 1.0F + power * 0.2F);
			GlStateManager.rotate(45.0F, 0.0F, -1.0F, 0.0F);
		}), own()));
		float pulled = Math.min((ticks + FrameTime.partialTicks()) / 25.0F, 1.0F);
		checkArms(client, new float[] {-0.97079635F, -0.8F, -0.97079635F - 0.6F * pulled, 0.4F + 0.45F * pulled});
	}

	/** The pitch and yaw of the right arm and then of the left one, while the head looks to the side and down. */
	private static void checkArms(final Minecraft client, final float[] expected) {
		ModelBiped model = new ModelBiped();
		model.heldItemRight = 1;
		float yaw = (float) Math.toDegrees(0.5);
		float pitch = (float) Math.toDegrees(0.25);
		model.setRotationAngles(0.0F, 0.0F, 0.0F, yaw, pitch, SCALE, client.thePlayer);
		float[] arms = {model.bipedRightArm.rotateAngleX, model.bipedRightArm.rotateAngleY, model.bipedLeftArm.rotateAngleX, model.bipedLeftArm.rotateAngleY};
		for (int index = 0; index < arms.length; index++) {
			check(Math.abs(arms[index] - expected[index]) < PRECISION, "the arms should be at " + Arrays.toString(expected) + ", not " + Arrays.toString(arms));
		}
	}
}
