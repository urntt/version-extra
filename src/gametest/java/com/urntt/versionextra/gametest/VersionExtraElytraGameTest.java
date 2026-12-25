package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.GROUND;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.client.glide.GlideSound;
import com.urntt.versionextra.glide.GlideRocket;
import com.urntt.versionextra.glide.GlideState;
import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.glide.GlidingPlayer;
import com.urntt.versionextra.item.ExtraItems;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockVine;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.ITickableSound;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityFireworkRocket;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import net.minecraft.world.ChunkCoordIntPair;

/**
 * Checks how an elytra is worn, how players glide with it, and how firework rockets pull them along. The expected ways were
 * calculated apart from the mod with the newer game's formulas and 1.8.9's cutoff of small movements.
 */
final class VersionExtraElytraGameTest implements ClientGameTest {
	private static final int DURABILITY = 432;
	/** Small differences in the look add up on a long way. */
	private static final double PRECISION = 0.005;
	private static final int CHEST = 3;
	private static final double HIGH = 150.0;
	/** The slots of the inventory's window for the chest and for the first item of the hotbar. */
	private static final int CHEST_WINDOW_SLOT = 6;
	private static final int HOTBAR_WINDOW_SLOT = 36;
	private static final int REACT_TICKS = 40;
	private static final int NO_CHUNK_TICKS = 10;
	private static final double OTHER_CHUNK = 40.5;
	/** The speed that a rocket soon gives someone who looks up by 20 degrees. */
	private static final double ROCKET_UP = 0.6098;
	private static final double ROCKET_AHEAD = 1.5628;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		checkWearing(context);
		checkDispenser(context);
		checkStart(context);
		checkWays(context);
		checkSize(context);
		checkEnds(context);
		checkWall(context);
		checkFall(context);
		checkConnection(context);
		checkMissingGround(context);
		checkRockets(context);
		checkStars(context);
		context.leaveWorld();
	}

	// Wearing

	private static ItemStack worn(final EntityPlayer player) {
		return player.getEquipmentInSlot(CHEST);
	}

	private static void wear(final ClientGameTestContext context, final int damage) {
		context.runOnServer(server -> player(server).setCurrentItemOrArmor(CHEST, new ItemStack(ExtraItems.ELYTRA, 1, damage)));
		context.waitFor("the elytra on the player's chest",
				client -> worn(client.thePlayer) != null && worn(client.thePlayer).getItemDamage() == damage);
	}

	private static void checkWearing(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			ItemStack elytra = new ItemStack(ExtraItems.ELYTRA);
			check(elytra.getMaxDamage() == DURABILITY && elytra.getMaxStackSize() == 1 && elytra.getRarity() == EnumRarity.EPIC,
					"an elytra should last for " + DURABILITY + " seconds and be epic");
			player(server).inventory.currentItem = 0;
			player(server).inventory.setInventorySlotContents(0, elytra);
		});
		context.waitFor("the elytra in the player's hand", client -> client.thePlayer.getHeldItem() != null);
		context.waitTicks(REACT_TICKS);
		PlayedSounds.take(context);
		use(context);
		context.waitFor("the elytra on the player", client -> worn(client.thePlayer) != null && client.thePlayer.getHeldItem() == null);
		TestWorld.waitForAnswer(context, 3);
		check(PlayedSounds.takeNames(context, "").equals("item.armor.equip_elytra"), "putting an elytra on should be heard once");
		context.runOnServer(server -> {
			check(worn(player(server)).getItem() == ExtraItems.ELYTRA && player(server).getHeldItem() == null, "the server should agree");
			player(server).inventory.setInventorySlotContents(0, new ItemStack(ExtraItems.ELYTRA, 1, 5));
			player(server).setCurrentItemOrArmor(CHEST, new ItemStack(Items.iron_chestplate, 1, 9));
		});
		context.waitFor("the worn elytra in the hand", client -> client.thePlayer.getHeldItem() != null
				&& worn(client.thePlayer).getItem() == Items.iron_chestplate);
		use(context);
		context.waitFor("the elytra instead of the chestplate", client -> worn(client.thePlayer).getItem() == ExtraItems.ELYTRA
				&& client.thePlayer.getHeldItem().getItem() == Items.iron_chestplate);
		context.runOnServer(server -> check(worn(player(server)).getItemDamage() == 5 && player(server).getHeldItem().getItemDamage() == 9,
				"both should keep their damage"));
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			player.setCurrentItemOrArmor(CHEST, null);
			player.inventory.setInventorySlotContents(0, new ItemStack(ExtraItems.ELYTRA));
			Container window = player.inventoryContainer;
			check(!window.getSlot(CHEST_WINDOW_SLOT - 1).isItemValid(player.getHeldItem())
					&& window.getSlot(CHEST_WINDOW_SLOT).isItemValid(player.getHeldItem()), "an elytra should only go on the chest");
			window.slotClick(HOTBAR_WINDOW_SLOT, 0, 1, player);
			check(worn(player) != null && player.getHeldItem() == null, "a shift-click should put the elytra on");
			player.inventory.setInventorySlotContents(0, new ItemStack(ExtraItems.ELYTRA));
			window.slotClick(HOTBAR_WINDOW_SLOT, 0, 1, player);
			check(player.getHeldItem() == null && player.inventory.hasItem(ExtraItems.ELYTRA), "a second one should go to the other slots");
			player.inventory.clear();
			check(player.replaceItemInInventory(100 + CHEST - 1, new ItemStack(ExtraItems.ELYTRA)) && worn(player) != null
					&& !player.replaceItemInInventory(100 + CHEST, new ItemStack(ExtraItems.ELYTRA)), "commands should put it on the chest");
			player.inventory.clear();
			ItemStack broken = new ItemStack(ExtraItems.ELYTRA, 1, DURABILITY - 1);
			check(broken.getItem().isRepairable() && !broken.getItem().getIsRepairable(broken, new ItemStack(Items.leather)),
					"two elytras should repair each other, and nothing else");
		});
	}

	private static void use(final ClientGameTestContext context) {
		context.pressKey(context.computeOnClient(client -> client.gameSettings.keyBindUseItem));
		context.waitTick();
	}

	private static void checkDispenser(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			player(server).inventory.clear();
			BlockPos place = new BlockPos(0, GROUND, -3);
			world(server).setBlockState(place, Blocks.dispenser.getDefaultState().withProperty(BlockDispenser.FACING, EnumFacing.SOUTH));
			TileEntityDispenser dispenser = (TileEntityDispenser) world(server).getTileEntity(place);
			dispenser.setInventorySlotContents(0, new ItemStack(ExtraItems.ELYTRA));
			player(server).setPositionAndUpdate(0.5, GROUND, -1.5);
			Blocks.dispenser.updateTick(world(server), place, world(server).getBlockState(place), world(server).rand);
			check(worn(player(server)) != null && dispenser.getStackInSlot(0) == null, "a dispenser should put the elytra on the player");

			EntityArmorStand stand = new EntityArmorStand(world(server), 5.5, GROUND, 0.5);
			player(server).inventory.setInventorySlotContents(0, new ItemStack(ExtraItems.ELYTRA));
			stand.interactAt(player(server), new Vec3(0.0, 1.2, 0.0));
			check(stand.getEquipmentInSlot(CHEST) != null && stand.getHeldItem() == null && player(server).getHeldItem() == null,
					"the elytra should go on the armor stand's back");
			stand.interactAt(player(server), new Vec3(0.0, 1.2, 0.0));
			check(stand.getEquipmentInSlot(CHEST) == null && player(server).getHeldItem() != null, "and come off again");
			world(server).setBlockToAir(place);
			player(server).inventory.clear();
		});
	}

	// Starting

	private static boolean glides(final Minecraft client) {
		return Gliding.isGliding(client.thePlayer);
	}

	private static boolean serverGlides(final ClientGameTestContext context) {
		TestWorld.waitForAnswer(context, 3);
		return context.computeOnServer(server -> Gliding.isGliding(player(server)));
	}

	/** Lets the player fall from high above, looking to the south. */
	private static void drop(final ClientGameTestContext context) {
		context.runCommand("tp @p 0.5 " + HIGH + " 0.5 0 0");
		context.waitFor("the player to fall", client -> client.thePlayer.posY > HIGH - 20.0 && client.thePlayer.posY < HIGH - 1.0
				&& !client.thePlayer.onGround && Math.abs(client.thePlayer.posZ - 0.5) < 0.1);
	}

	private static void land(final ClientGameTestContext context) {
		context.runOnServer(server -> player(server).fallDistance = 0.0F);
		context.runCommand("tp @p 0.5 " + GROUND + " 0.5 0 0");
		context.waitFor("the player on the ground", client -> client.thePlayer.onGround && Math.abs(client.thePlayer.posY - GROUND) < 0.01);
		TestWorld.waitForAnswer(context, 3);
		context.runOnServer(server -> {
			player(server).setHealth(player(server).getMaxHealth());
			player(server).fallDistance = 0.0F;
		});
	}

	private static void pressJump(final ClientGameTestContext context) {
		context.holdKey(settings -> settings.keyBindJump);
		context.waitTicks(2);
		context.releaseKey(settings -> settings.keyBindJump);
		context.waitTick();
	}

	/** Lets the player glide from high above. */
	private static void glide(final ClientGameTestContext context) {
		drop(context);
		pressJump(context);
		check(context.computeOnClient(VersionExtraElytraGameTest::glides), "the player should glide");
		check(serverGlides(context), "the server should let the player glide");
	}

	private static void checkStart(final ClientGameTestContext context) {
		wear(context, 0);
		context.waitFor("the player to stand", client -> client.thePlayer.onGround);
		context.waitTicks(2);
		context.holdKey(settings -> settings.keyBindJump);
		context.waitFor("the player to jump", client -> client.thePlayer.posY > GROUND + 0.5);
		check(!context.computeOnClient(VersionExtraElytraGameTest::glides), "jumping from the ground should not spread the wings");
		context.releaseKey(settings -> settings.keyBindJump);
		context.waitFor("the player to land", client -> client.thePlayer.onGround);
		drop(context);
		check(!serverGlides(context), "falling should not spread the wings");
		PlayedSounds.take(context);
		pressJump(context);
		check(context.computeOnClient(VersionExtraElytraGameTest::glides) && serverGlides(context), "jumping in the air should spread the wings");
		checkWind(context);
		pressJump(context);
		check(context.computeOnClient(VersionExtraElytraGameTest::glides), "jumping again should change nothing");
		land(context);
		check(!context.computeOnClient(VersionExtraElytraGameTest::glides) && !serverGlides(context), "the ground should end the flight");

		wear(context, DURABILITY - 1);
		drop(context);
		pressJump(context);
		check(!context.computeOnClient(VersionExtraElytraGameTest::glides), "a worn-out elytra should not carry anyone");
		land(context);

		wear(context, 0);
		context.runOnServer(server -> world(server).setBlockState(new BlockPos(0, 100, 0), Blocks.water.getDefaultState()));
		context.waitFor("the water", client -> client.theWorld.getBlockState(new BlockPos(0, 100, 0)).getBlock().getMaterial().isLiquid());
		boolean inWater = context.computeOnClient(client -> {
			EntityPlayerSP player = client.thePlayer;
			Vec3 place = player.getPositionVector();
			player.setPosition(0.5, 100.1, 0.5);
			player.onGround = false;
			player.handleWaterMovement();
			boolean isWet = player.isInWater();
			boolean started = Gliding.start(player);
			player.setPosition(place.xCoord, place.yCoord, place.zCoord);
			player.handleWaterMovement();
			return isWet && !started;
		});
		check(inWater, "nobody should start in water");
		context.runOnServer(server -> world(server).setBlockToAir(new BlockPos(0, 100, 0)));

		// The server has the last word.
		drop(context);
		context.runOnServer(server -> player(server).inventory.armorInventory[CHEST - 1] = new ItemStack(ExtraItems.ELYTRA, 1, DURABILITY - 1));
		boolean refused = context.computeOnClient(client -> {
			client.thePlayer.inventory.armorInventory[CHEST - 1] = new ItemStack(ExtraItems.ELYTRA);
			return Gliding.isGliding(client.thePlayer);
		});
		check(!refused, "the player should not glide yet");
		context.holdKey(settings -> settings.keyBindJump);
		context.waitTick();
		TestWorld.waitForAnswer(context, 4);
		context.releaseKey(settings -> settings.keyBindJump);
		check(!context.computeOnClient(VersionExtraElytraGameTest::glides), "the server should end a flight that it does not allow");
		land(context);

		context.runCommand("gamemode 1 @p");
		wear(context, 0);
		drop(context);
		// Pressed twice in a short time, jump turns creative flight on.
		context.holdKey(settings -> settings.keyBindJump);
		context.waitTick();
		context.releaseKey(settings -> settings.keyBindJump);
		context.waitTick();
		check(context.computeOnClient(VersionExtraElytraGameTest::glides), "creative players should glide too");
		context.holdKey(settings -> settings.keyBindJump);
		context.waitTick();
		context.releaseKey(settings -> settings.keyBindJump);
		context.waitFor("the player to fly", client -> client.thePlayer.capabilities.isFlying);
		check(!serverGlides(context) && !context.computeOnClient(VersionExtraElytraGameTest::glides), "creative flight should end gliding");
		context.runCommand("gamemode 0 @p");
		land(context);
	}

	/** The wind that only the player hears: silent at first, then as loud as they are fast. */
	private static void checkWind(final ClientGameTestContext context) {
		List<ISound> sounds = PlayedSounds.take(context);
		check(sounds.size() == 1 && sounds.get(0).getSoundLocation().getResourcePath().equals("item.elytra.flying") && sounds.get(0).canRepeat(),
				"the wind should blow, but there were " + sounds.size() + " sounds");
		ISound wind = sounds.get(0);
		check(wind.getVolume() == 0.0F, "the wind should be silent at first");
		context.runOnClient(client -> {
			EntityPlayerSP player = client.thePlayer;
			Vec3 before = new Vec3(player.motionX, player.motionY, player.motionZ);
			// The test decides how much time passes for it.
			ITickableSound sound = (ITickableSound) wind;
			Internals.set(sound, GlideSound.class, "ticks", 0);
			expectWind(player, sound, 20, 1.0, 0.0F, 1.0F);
			expectWind(player, sound, 10, 1.0, 0.125F, 1.0F);
			expectWind(player, sound, 10, 1.0, 0.25F, 1.0F);
			expectWind(player, sound, 1, 1.9, 0.9025F, 1.1025F);
			expectWind(player, sound, 1, 3.0, 1.0F, 1.2F);
			expectWind(player, sound, 1, 0.0, 0.0F, 1.0F);
			player.motionX = before.xCoord;
			player.motionY = before.yCoord;
			player.motionZ = before.zCoord;
			check(!sound.isDonePlaying(), "the wind should blow for the whole flight");
			Gliding.set(player, false);
			sound.update();
			check(sound.isDonePlaying(), "and then stop");
			Gliding.set(player, true);
		});
	}

	private static void expectWind(final EntityPlayerSP player, final ITickableSound wind, final int ticks, final double speed, final float volume,
			final float pitch) {
		for (int tick = 0; tick < ticks; tick++) {
			player.motionX = 0.0;
			player.motionY = -speed;
			player.motionZ = 0.0;
			wind.update();
		}
		LOGGER.info("At a speed of {}, the wind has the volume {} and the pitch {}", speed, wind.getVolume(), wind.getPitch());
		check(Math.abs(wind.getVolume() - volume) < 1.0E-4 && Math.abs(wind.getPitch() - pitch) < 1.0E-4,
				"the wind should have the volume " + volume + " and the pitch " + pitch);
	}

	// Gliding

	/** One row for each measured tick: the tick, the way since the start to the south and up, and then the speed. */
	private static void checkWays(final ClientGameTestContext context) {
		wear(context, 0);
		checkWay(context, "level", 0.0F, 0.0F, new Vec3(0.0, -0.5, 0.0), new double[][] {
				{1, 0.0, -0.45864, 0.04633, 0.0, -0.45864, 0.04633},
				{10, 0.0, -3.36842, 1.99786, 0.0, -0.24935, 0.32354},
				{40, 0.0, -8.58230, 18.24524, 0.0, -0.15180, 0.69145}});
		checkWay(context, "diving", 0.0F, 45.0F, new Vec3(0.0, 0.0, 0.5), new double[][] {
				{1, 0.0, -0.04655, 0.49723, 0.0, -0.04655, 0.49723},
				{10, 0.0, -2.09681, 5.14508, 0.0, -0.34460, 0.54938},
				{40, 0.0, -18.40417, 29.50583, 0.0, -0.63600, 1.09153}});
		checkWay(context, "climbing", 0.0F, -30.0F, new Vec3(0.0, 0.0, 1.5), new double[][] {
				{1, 0.0, 0.06235, 1.46061, 0.0, 0.06235, 1.46061},
				{10, 0.0, 2.73506, 12.90682, 0.0, 0.44633, 1.13306},
				{40, 0.0, 20.46315, 35.51796, 0.0, 0.52305, 0.48602}});
		checkWay(context, "turning", -90.0F, 10.0F, new Vec3(0.0, 0.0, 1.0), new double[][] {
				{1, 0.10088, -0.01930, 0.89100, 0.10088, -0.01930, 0.89100},
				{10, 3.34445, -0.76731, 5.59664, 0.47768, -0.11834, 0.31534},
				{40, 22.84560, -5.42973, 8.09348, 0.78420, -0.16650, 0.00989}});
	}

	private static void checkWay(final ClientGameTestContext context, final String name, final float yaw, final float pitch, final Vec3 speed,
			final double[][] expected) {
		glide(context);
		double[] from = context.computeOnClient(client -> {
			aim(client.thePlayer, yaw, pitch);
			client.thePlayer.motionX = speed.xCoord;
			client.thePlayer.motionY = speed.yCoord;
			client.thePlayer.motionZ = speed.zCoord;
			return place(client.thePlayer);
		});
		int tick = 0;
		double worst = 0.0;
		StringBuilder way = new StringBuilder();
		for (double[] row : expected) {
			context.waitTicks((int) row[0] - tick);
			tick = (int) row[0];
			double[] now = context.computeOnClient(client -> place(client.thePlayer));
			for (int part = 0; part < now.length; part++) {
				double value = part < 3 ? now[part] - from[part] : now[part];
				way.append(String.format(" %.5f", value));
				worst = Math.max(worst, Math.abs(value - row[part + 1]));
			}
		}
		LOGGER.info("The way of a {} player, off by up to {}:{}", name, worst, way);
		check(worst < PRECISION, "a " + name + " player should go another way than" + way);
		land(context);
	}

	private static double[] place(final EntityPlayer player) {
		return new double[] {player.posX, player.posY, player.posZ, player.motionX, player.motionY, player.motionZ};
	}

	private static void aim(final EntityPlayer player, final float yaw, final float pitch) {
		player.rotationYaw = yaw;
		player.prevRotationYaw = yaw;
		player.rotationPitch = pitch;
		player.prevRotationPitch = pitch;
	}

	private static void checkSize(final ClientGameTestContext context) {
		glide(context);
		context.runOnClient(client -> checkSize(client.thePlayer, true));
		context.runOnServer(server -> checkSize(player(server), true));
		land(context);
		context.waitTicks(2);
		context.runOnClient(client -> checkSize(client.thePlayer, false));
		context.runOnServer(server -> checkSize(player(server), false));
		// Under a ceiling, the player stays low until there is room.
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			world(server).setBlockState(new BlockPos(0, GROUND + 1.0, 0), Blocks.stone.getDefaultState());
			player.setPosition(0.5, GROUND + 0.1, 0.5);
			player.onGround = false;
			Gliding.set(player, true);
			player.onUpdateEntity();
			player.onGround = true;
			player.onUpdateEntity();
			check(!Gliding.isGliding(player), "the flight should be over");
			checkSize(player, true);
			world(server).setBlockToAir(new BlockPos(0, GROUND + 1.0, 0));
			player.onUpdateEntity();
			checkSize(player, false);
		});
		land(context);
	}

	private static void checkSize(final EntityPlayer player, final boolean isLow) {
		GlideState state = ((GlidingPlayer) player).versionextra$glide();
		AxisAlignedBB box = player.getEntityBoundingBox();
		LOGGER.info("A player whose glide has lasted for {} ticks is {} high", state.ticks(), box.maxY - box.minY);
		check(state.isLow() == isLow, "the player should be " + (isLow ? "low" : "standing"));
		check(Math.abs(box.maxY - box.minY - (isLow ? 0.6 : 1.8)) < 1.0E-5 && Math.abs(box.maxX - box.minX - 0.6) < 1.0E-5,
				"the player's box should be " + (isLow ? "0.6" : "1.8") + " high, not " + box);
		check(Math.abs(player.getEyeHeight() - (isLow ? 0.4F : 1.62F)) < 1.0E-5, "the player's eyes should be elsewhere than " + player.getEyeHeight());
	}

	// On the server alone, where one call is one tick

	/** Lets the server's player glide to the south at 1.5 blocks per tick. */
	private static EntityPlayerMP glider(final MinecraftServer server, final double height) {
		EntityPlayerMP player = player(server);
		player.setPosition(0.5, height, 0.5);
		aim(player, 0.0F, 0.0F);
		player.rotationYawHead = 0.0F;
		player.motionX = 0.0;
		player.motionY = 0.0;
		player.motionZ = 1.5;
		player.onGround = false;
		player.fallDistance = 0.0F;
		player.hurtResistantTime = 0;
		player.setHealth(player.getMaxHealth());
		player.setCurrentItemOrArmor(CHEST, new ItemStack(ExtraItems.ELYTRA));
		Gliding.set(player, false);
		player.onUpdateEntity();
		player.motionZ = 1.5;
		Gliding.set(player, true);
		return player;
	}

	private static void checkEnds(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityPlayerMP player = glider(server, 60.0);
			for (int tick = 1; tick <= 45; tick++) {
				player.motionZ = 0.0;
				player.onUpdateEntity();
				check(worn(player).getItemDamage() == tick / 20, "after " + tick + " ticks, the elytra should not have a damage of "
						+ worn(player).getItemDamage());
			}
			worn(player).setItemDamage(DURABILITY - 1);
			player.onUpdateEntity();
			check(!Gliding.isGliding(player), "a worn-out elytra should end the flight");

			checkEnd(server, "taking the elytra off", ending -> ending.setCurrentItemOrArmor(CHEST, null));
			checkEnd(server, "touching the ground", ending -> ending.onGround = true);
			checkEnd(server, "flying", ending -> ending.capabilities.isFlying = true);
			player(server).capabilities.isFlying = false;
			EntityPig pig = new EntityPig(world(server));
			pig.setPosition(0.5, 60.0, 0.5);
			world(server).spawnEntityInWorld(pig);
			checkEnd(server, "riding", ending -> ending.mountEntity(pig));
			player(server).mountEntity(null);
			pig.setDead();

			IBlockState ladder = Blocks.ladder.getDefaultState().withProperty(BlockLadder.FACING, EnumFacing.SOUTH);
			checkEnd(server, "a ladder", ending -> world(server).setBlockState(new BlockPos(ending.getPositionVector()), ladder, 2));
			world(server).setBlockToAir(new BlockPos(player(server).getPositionVector()));
			player = glider(server, 60.0);
			// The player goes down a bit.
			BlockPos place = new BlockPos(player.getPositionVector()).down();
			world(server).setBlockState(place, Blocks.vine.getDefaultState().withProperty(BlockVine.NORTH, true), 2);
			world(server).setBlockState(place.up(), Blocks.vine.getDefaultState().withProperty(BlockVine.NORTH, true), 2);
			player.motionZ = 0.0;
			player.onUpdateEntity();
			check(player.isOnLadder() && Gliding.isGliding(player), "vines should not end the flight");
			world(server).setBlockToAir(place);
			world(server).setBlockToAir(place.up());

			NBTTagCompound tag = new NBTTagCompound();
			player.writeToNBT(tag);
			Gliding.set(player, false);
			player.readFromNBT(tag);
			check(Gliding.isGliding(player), "the flight should go on after the world was saved");
			Gliding.set(player, false);
		});
		land(context);
	}

	private static void checkEnd(final MinecraftServer server, final String reason, final Consumer<EntityPlayerMP> change) {
		EntityPlayerMP player = glider(server, 60.0);
		player.onUpdateEntity();
		player.motionZ = 0.0;
		check(Gliding.isGliding(player), "the player should glide before " + reason);
		change.accept(player);
		player.onUpdateEntity();
		check(!Gliding.isGliding(player), reason + " should end the flight");
	}

	private static void checkWall(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			for (int y = 58; y < 63; y++) {
				world(server).setBlockState(new BlockPos(0, y, 5), Blocks.stone.getDefaultState());
			}
			for (double speed : new double[] {1.5, 0.4}) {
				EntityPlayerMP player = glider(server, 60.0);
				player.motionZ = speed;
				double before = 0.0;
				for (int tick = 0; tick < 30 && !player.isCollidedHorizontally; tick++) {
					before = player.motionZ;
					player.onUpdateEntity();
				}
				float hurt = player.getMaxHealth() - player.getHealth();
				float expected = (float) Math.max(before * 10.0 - 3.0, 0.0);
				LOGGER.info("Flying into a wall at {} hurts by {}", before, hurt);
				check(player.isCollidedHorizontally && Math.abs(hurt - expected) < 1.0E-3, "the wall should hurt by " + expected + ", not " + hurt);
				check(speed < 1.0 || hurt > 8.0, "a fast flight should hurt more");
			}
			for (int y = 58; y < 63; y++) {
				world(server).setBlockToAir(new BlockPos(0, y, 5));
			}
			player(server).setCurrentItemOrArmor(CHEST, null);
			Gliding.set(player(server), false);
		});
		land(context);
	}

	/** Someone who comes down slowly takes no damage from a fall, however high they were. */
	private static void checkFall(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityPlayerMP player = glider(server, 60.0);
			player.fallDistance = 50.0F;
			player.motionY = -0.4;
			player.onUpdateEntity();
			check(player.fallDistance == 1.0F, "a slow glide should end the fall, not leave " + player.fallDistance);
			player.fallDistance = 50.0F;
			player.motionY = -0.6;
			player.onUpdateEntity();
			check(player.fallDistance > 49.0F, "a fast one should not");
			Gliding.set(player, false);
			player.fallDistance = 0.0F;
		});
		land(context);
	}

	/** What the server's connection allows. */
	private static void checkConnection(final ClientGameTestContext context) {
		wear(context, 0);
		context.runOnServer(server -> server.setAllowFlight(false));
		glide(context);
		int[] ticks = new int[1];
		while (ticks[0] < 120) {
			context.waitTick();
			ticks[0]++;
			check(context.computeOnClient(client -> client.thePlayer != null && glides(client)), "nobody should be kicked for gliding");
		}
		TestWorld.waitForAnswer(context, 5);
		check(context.computeOnServer(server -> server.getConfigurationManager().getPlayerList().size()) == 1, "the player should still be there");
		// The owner of a world may move as they like, everyone else 10 blocks in a tick, and gliding players 17.
		String owner = context.computeOnServer(server -> {
			String name = server.getServerOwner();
			server.setServerOwner(null);
			return name;
		});
		check(jumps(context, 15.0), "a gliding player may go 15 blocks in a tick");
		check(!jumps(context, 18.0), "but not 18");
		land(context);
		check(!jumps(context, 12.0) && jumps(context, 8.0), "and others not even 12");
		context.runOnServer(server -> {
			server.setServerOwner(owner);
			server.setAllowFlight(true);
		});
		land(context);
	}

	/** Whether the server lets the player go that far to the south at once. */
	/** Someone who glides to where the chunk has yet to come must not get stuck in the ground. */
	private static void checkMissingGround(final ClientGameTestContext context) {
		glide(context);
		context.runCommand("tp @p 0.5 " + HIGH + " " + OTHER_CHUNK + " 0 0");
		context.waitFor("the player above another chunk", client -> client.thePlayer.addedToChunk && client.thePlayer.chunkCoordZ == (int) OTHER_CHUNK >> 4);
		context.runOnClient(client -> client.theWorld.doPreChunk(0, 0, false));
		context.runCommand("tp @p 0.5 " + GROUND + " 0.5 0 0");
		context.waitTicks(NO_CHUNK_TICKS);
		check(context.computeOnClient(client -> glides(client) && client.theWorld.getChunkFromChunkCoords(0, 0).isEmpty()),
				"the player should still glide as long as there is no ground");
		context.runOnServer(server -> player(server).loadedChunks.add(new ChunkCoordIntPair(0, 0)));
		context.waitFor("the chunk", client -> !client.theWorld.getChunkFromChunkCoords(0, 0).isEmpty());
		context.waitFor("the player to land", client -> client.thePlayer.onGround && client.thePlayer.posY == GROUND && !glides(client));
		TestWorld.waitForAnswer(context, 3);
		double height = context.computeOnServer(server -> player(server).posY);
		LOGGER.info("The ground came later than the player, who is at {} now", height);
		check(height == GROUND && !serverGlides(context), "the player should stand on the ground, not at " + height);
	}

	private static boolean jumps(final ClientGameTestContext context, final double distance) {
		TestWorld.waitForAnswer(context, 3);
		double from = context.computeOnServer(server -> player(server).posZ);
		context.runOnClient(client -> client.thePlayer.setPosition(client.thePlayer.posX, client.thePlayer.posY, client.thePlayer.posZ + distance));
		context.waitTicks(2);
		TestWorld.waitForAnswer(context, 3);
		double way = context.computeOnServer(server -> player(server).posZ) - from;
		LOGGER.info("A step of {} to the south moved the player by {}", distance, way);
		return way > distance - 1.0;
	}

	// Rockets

	private static ItemStack rocket(final int stars) {
		ItemStack stack = new ItemStack(Items.fireworks, 3);
		NBTTagCompound tag = stack.getSubCompound("Fireworks", true);
		tag.setByte("Flight", (byte) 1);
		NBTTagList explosions = new NBTTagList();
		for (int star = 0; star < stars; star++) {
			NBTTagCompound explosion = new NBTTagCompound();
			explosion.setIntArray("Colors", new int[] {0xFF0000});
			explosions.appendTag(explosion);
		}
		tag.setTag("Explosions", explosions);
		return stack;
	}

	private static void hold(final ClientGameTestContext context, final ItemStack stack) {
		context.runOnServer(server -> {
			player(server).inventory.currentItem = 0;
			player(server).inventory.setInventorySlotContents(0, stack.copy());
		});
		context.waitFor("the item in the player's hand", client -> ItemStack.areItemStacksEqual(client.thePlayer.getHeldItem(), stack));
	}

	private static List<Entity> rockets(final Minecraft client) {
		List<Entity> rockets = new ArrayList<>();
		for (Entity entity : client.theWorld.loadedEntityList) {
			if (entity instanceof EntityFireworkRocket) {
				rockets.add(entity);
			}
		}
		return rockets;
	}

	private static void checkRockets(final ClientGameTestContext context) {
		wear(context, 0);
		hold(context, rocket(0));
		use(context);
		TestWorld.waitForAnswer(context, 2);
		check(context.computeOnClient(client -> rockets(client).isEmpty() && client.thePlayer.getHeldItem().stackSize == 3),
				"a rocket should do nothing in the air for someone on the ground");
		glide(context);
		PlayedSounds.take(context);
		context.runOnClient(client -> aim(client.thePlayer, 0.0F, -20.0F));
		use(context);
		context.waitFor("the rocket", client -> rockets(client).size() == 1);
		context.runOnClient(client -> {
			Entity rocket = rockets(client).get(0);
			check(rocket instanceof GlideRocket && !rocket.isInRangeToRenderDist(1.0), "the rocket itself should not be seen");
			check(client.thePlayer.getHeldItem().stackSize == 2, "one rocket should be used up");
		});
		context.waitTicks(12);
		// Where the pull and the drag are the same: this is what the formulas come to.
		context.runOnClient(client -> {
			EntityPlayerSP player = client.thePlayer;
			LOGGER.info("A rocket pulls the player at {} {} {}", player.motionX, player.motionY, player.motionZ);
			check(Math.abs(player.motionX) < 0.01 && Math.abs(player.motionY - ROCKET_UP) < 0.005 && Math.abs(player.motionZ - ROCKET_AHEAD) < 0.005,
					"a rocket should pull at another speed than " + player.motionY + " " + player.motionZ);
			Entity rocket = rockets(client).get(0);
			check(Math.abs(rocket.posX - (player.posX - 0.5 * Math.cos(Math.toRadians(10.0)))) < 0.01
					&& Math.abs(rocket.posZ - (player.posZ + 0.5 * Math.cos(Math.toRadians(80.0)))) < 0.01, "the rocket should be in the right hand");
		});
		int[] life = {12};
		while (!context.computeOnClient(client -> rockets(client).isEmpty())) {
			context.waitTick();
			check(life[0]++ < 60, "the rocket should burn out");
		}
		LOGGER.info("The rocket burned for about {} ticks", life[0]);
		check(life[0] >= 18 && life[0] <= 38, "a rocket of the first level should burn for one to one and a half seconds, not " + life[0]);
		check(context.computeOnServer(server -> player(server).getHealth() == player(server).getMaxHealth()), "without stars, it should not hurt");

		// Against a block, the rocket still is for the player.
		int before = context.computeOnServer(server -> player(server).getHeldItem().stackSize);
		context.runOnServer(server -> check(!player(server).getHeldItem().getItem().onItemUse(player(server).getHeldItem(), player(server),
				world(server), new BlockPos(0, 4, 0), EnumFacing.UP, 0.5F, 1.0F, 0.5F) && before == player(server).getHeldItem().stackSize,
				"gliding players should not place rockets"));
		land(context);
	}

	private static void checkStars(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			for (int stars : new int[] {0, 1, 3}) {
				EntityPlayerMP player = glider(server, 60.0);
				EntityPig near = pig(server, 3.0);
				EntityPig hidden = pig(server, -3.0);
				EntityPig far = pig(server, 5.6);
				BlockPos wall = new BlockPos(-1.0, 60.0, 0.0);
				world(server).setBlockState(wall, Blocks.stone.getDefaultState());
				world(server).setBlockState(wall.up(), Blocks.stone.getDefaultState());
				GlideRocket rocket = new GlideRocket(world(server), rocket(stars), player);
				world(server).spawnEntityInWorld(rocket);
				int ticks = 0;
				while (!rocket.isDead) {
					player.setPosition(0.5, 60.0, 0.5);
					player.motionX = 0.0;
					player.motionY = 0.0;
					player.motionZ = 0.0;
					Gliding.set(player, false);
					rocket.onUpdate();
					check(++ticks < 60, "the rocket should explode");
				}
				float own = player.getMaxHealth() - player.getHealth();
				float others = near.getMaxHealth() - near.getHealth();
				double distance = rocket.getDistanceToEntity(near);
				double expected = stars == 0 ? 0.0 : (5.0 + 2.0 * stars) * Math.sqrt((5.0 - distance) / 5.0);
				LOGGER.info("After {} ticks, a rocket with {} stars hurts the player by {} and a pig {} blocks away by {}", ticks, stars, own, distance,
						others);
				check(ticks >= 21 && ticks <= 32, "the rocket should not fly for " + ticks + " ticks");
				check(own == (stars == 0 ? 0.0F : 5.0F + 2.0F * stars), "the stars should not hurt the player by " + own);
				check(Math.abs(others - Math.min(expected, near.getMaxHealth())) < 0.01, "the pig should be hurt by " + expected + ", not " + others);
				check(hidden.getHealth() == hidden.getMaxHealth() && far.getHealth() == far.getMaxHealth(),
						"pigs behind a wall and far away should not be hurt");
				world(server).setBlockToAir(wall);
				world(server).setBlockToAir(wall.up());
				near.setDead();
				hidden.setDead();
				far.setDead();
			}
			// On the way, a pig ends the flight at once, and a block only if there are stars.
			EntityPlayerMP player = glider(server, 60.0);
			world(server).setBlockState(new BlockPos(0, 60, 2), Blocks.stone.getDefaultState());
			check(!explodes(server, player, 0) && explodes(server, player, 1), "a rocket with stars should explode at a wall");
			world(server).setBlockToAir(new BlockPos(0, 60, 2));
			check(!explodes(server, player, 1), "but not in free air");
			EntityPig pig = pig(server, 0.0);
			pig.setPosition(0.0, 59.7, 2.3);
			check(explodes(server, player, 0), "a pig should stop every rocket");
			pig.setDead();
			player.setHealth(player.getMaxHealth());
			player.inventory.clear();
			Gliding.set(player, false);
		});
		land(context);
	}

	private static boolean explodes(final MinecraftServer server, final EntityPlayerMP player, final int stars) {
		player.setPosition(0.5, 60.0, 0.5);
		player.motionX = 0.0;
		player.motionY = 0.0;
		player.motionZ = 1.5;
		player.hurtResistantTime = 0;
		player.setHealth(player.getMaxHealth());
		Gliding.set(player, true);
		GlideRocket rocket = new GlideRocket(world(server), rocket(stars), player);
		rocket.onUpdate();
		return rocket.isDead;
	}

	private static EntityPig pig(final MinecraftServer server, final double x) {
		EntityPig pig = new EntityPig(world(server));
		pig.setPosition(0.5 + x, 60.0, 0.5);
		world(server).spawnEntityInWorld(pig);
		return pig;
	}
}
