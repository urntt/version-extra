package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.TestWorld.GROUND;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.cooldown.Cooldowns;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.wind.EntityWindCharge;
import com.urntt.versionextra.wind.SoftFalls;
import com.urntt.versionextra.wind.WindBurst;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.minecraft.block.Block;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings.GameType;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Checks wind charges: how they are made, thrown, and fly, and what their burst does. */
final class VersionExtraWindGameTest implements ClientGameTest {
	private static final BlockPos DISPENSER = new BlockPos(6, 4, 6);
	private static final Vec3 CENTER = new Vec3(8.5, GROUND + 6.5, 8.5);
	private static final BlockPos MOVED = new BlockPos(9, 10, 8);
	private static final double SMALL = 1.0E-6;
	private static final double SPEED = 1.5;
	/** How much a throw can miss in each direction, with the speed. */
	private static final double DEVIATION = 0.0172275 * SPEED + SMALL;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(server -> checkMade(craft(server, new ItemStack(ExtraItems.BREEZE_ROD)), ExtraItems.WIND_CHARGE, 4));
		context.runOnServer(VersionExtraWindGameTest::checkThrow);
		checkHolding(context);
		context.runOnServer(VersionExtraWindGameTest::checkFlight);
		context.runOnServer(VersionExtraWindGameTest::checkHits);
		context.runOnServer(VersionExtraWindGameTest::checkReturning);
		context.runOnServer(VersionExtraWindGameTest::checkPush);
		context.runOnServer(VersionExtraWindGameTest::checkUnmoved);
		context.runOnServer(VersionExtraWindGameTest::checkBlocks);
		context.runOnServer(VersionExtraWindGameTest::checkDispenser);
		context.runOnServer(VersionExtraWindGameTest::checkSaved);
		checkJump(context);
		context.runOnServer(VersionExtraWindGameTest::checkWaiting);
		checkFall(context);
		checkLooks(context);
		context.leaveWorld();
	}

	/** It starts at the eyes, takes the player's movement along, and then the next one has to wait. */
	private static void checkThrow(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		player.onGround = true;
		String standing = thrown(player, 0.0, 0.0);
		String walking = thrown(player, 0.3, 0.5);
		player.onGround = false;
		String jumping = thrown(player, 0.3, 0.5);
		player.onGround = true;
		LOGGER.info("The motion of a wind charge that someone throws who stands: {}, walks: {}, and jumps: {}", standing, walking, jumping);
		check(standing.equals("0.0 0.0 1.5") && walking.equals("0.3 0.0 1.5") && jumping.equals("0.3 0.5 1.5"),
				"a throw should take the player's movement along, not " + standing + "; " + walking + "; " + jumping);

		ItemStack stack = new ItemStack(ExtraItems.WIND_CHARGE, 3);
		player.inventory.mainInventory[player.inventory.currentItem] = stack;
		Cooldowns.start(player, ExtraItems.WIND_CHARGE, 0);
		use(player, stack);
		use(player, stack);
		List<EntityWindCharge> charges = charges(world(server));
		check(charges.size() == 1 && stack.stackSize == 2, "a second one should have to wait, but there are " + charges.size() + ", and " + stack.stackSize
				+ " are left");
		check(charges.get(0).getOwner() == player, "it should be the player's");
		float perTick = Cooldowns.remaining(player, ExtraItems.WIND_CHARGE, 0.0F) - Cooldowns.remaining(player, ExtraItems.WIND_CHARGE, 1.0F);
		check(Math.round(1.0F / perTick) == 10, "one should have to wait for 10 ticks, not " + 1.0F / perTick);
		charges.forEach(Entity::setDead);
		player.theItemInWorldManager.setGameType(GameType.CREATIVE);
		Cooldowns.start(player, ExtraItems.WIND_CHARGE, 0);
		use(player, stack);
		check(charges(world(server)).size() == 1 && stack.stackSize == 2, "in creative mode, none should be used up");
		player.theItemInWorldManager.setGameType(GameType.SURVIVAL);
		charges(world(server)).forEach(Entity::setDead);
	}

	/** Throws one right after the player moved that far, and describes its motion with one decimal. */
	private static String thrown(final EntityPlayerMP player, final double x, final double y) {
		double[] before = {player.posX, player.posY, player.posZ};
		player.setPosition(player.posX + x, player.posY + y, player.posZ);
		player.rotationYaw = 0.0F;
		player.rotationPitch = 0.0F;
		Cooldowns.start(player, ExtraItems.WIND_CHARGE, 0);
		use(player, new ItemStack(ExtraItems.WIND_CHARGE));
		List<EntityWindCharge> charges = charges(player.worldObj);
		check(charges.size() == 1, "one should fly, not " + charges.size());
		EntityWindCharge charge = charges.get(0);
		check(charge.posX == player.posX && charge.posY == player.posY + player.getEyeHeight() && charge.posZ == player.posZ, "it should start at the eyes");
		double sideways = charge.motionX - x;
		check(Math.abs(sideways) <= DEVIATION && Math.abs(charge.motionZ - SPEED) <= DEVIATION, "it should fly almost where the player looks, not "
				+ charge.motionX + " " + charge.motionZ);
		charge.setDead();
		player.setPosition(before[0], before[1], before[2]);
		return String.format(Locale.ROOT, "%.1f %.1f %.1f", Math.abs(charge.motionX), Math.abs(charge.motionY), charge.motionZ);
	}

	private static void use(final EntityPlayerMP player, final ItemStack stack) {
		player.theItemInWorldManager.tryUseItem(player, player.worldObj, stack);
	}

	private static List<EntityWindCharge> charges(final World world) {
		return ((WorldServer) world).getEntities(EntityWindCharge.class, Entity::isEntityAlive);
	}

	/** A player who holds the key throws one every ten ticks. */
	private static void checkHolding(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			player.inventory.mainInventory[player.inventory.currentItem] = new ItemStack(ExtraItems.WIND_CHARGE, 16);
		});
		TestWorld.waitForAnswer(context, 12);
		TestWorld.waitForPace(context);
		// Up, so that they do not push the player.
		context.runOnClient(client -> client.thePlayer.rotationPitch = -90.0F);
		PlayedSounds.take(context);
		context.holdKey(settings -> settings.keyBindUseItem);
		List<Integer> left = new ArrayList<>();
		for (int tick = 0; tick < 50; tick++) {
			left.add(context.computeOnClient(client -> client.thePlayer.getHeldItem().stackSize));
			context.waitTick();
		}
		context.releaseKey(settings -> settings.keyBindUseItem);
		context.runOnClient(client -> client.thePlayer.rotationPitch = 0.0F);
		TestWorld.waitForAnswer(context, 3);
		String sounds = PlayedSounds.takeNames(context, "entity.wind_charge.");
		int kept = context.computeOnServer(server -> player(server).getHeldItem().stackSize);
		LOGGER.info("How many are left while the key is held: {}, and then {} on the server; it sounds like {}", left, kept, sounds);
		int[] throwTicks = IntStream.range(1, left.size()).filter(tick -> left.get(tick) < left.get(tick - 1)).toArray();
		// A throw that comes too early for a slow server does not count, and the next one takes longer then.
		int least = IntStream.range(1, throwTicks.length).map(index -> throwTicks[index] - throwTicks[index - 1]).min().orElse(-1);
		// The game tries every four ticks, but the server's word that the time is over can come in between.
		check(least >= 10 && least <= 13, "the next one should come after 12 ticks or so, not " + least);
		check(kept <= 14 && kept >= 11, "the server should have thrown some, too, but has " + kept);
		check(sounds.startsWith("throw throw"), "the throws should be heard, not \"" + sounds + "\"");
		context.runOnServer(server -> {
			player(server).inventory.clear();
			charges(world(server)).forEach(Entity::setDead);
		});
		TestWorld.waitForAnswer(context, 12);
	}

	/** Neither gravity nor air nor water changes how it flies. High above the world it bursts. */
	private static void checkFlight(final MinecraftServer server) {
		WorldServer world = world(server);
		for (Block block : new Block[] {Blocks.air, Blocks.water}) {
			for (int z = 8; z < 16; z++) {
				world.setBlockState(new BlockPos(8, 10, z), block.getDefaultState(), 2);
			}
			EntityWindCharge charge = charge(world, null, 8.5, 10.5, 8.5, 0.0, 0.0, 0.5);
			for (int tick = 0; tick < 10; tick++) {
				tick(charge);
			}
			LOGGER.info("After ten ticks in {}, a wind charge is {} further and {} lower", block.getLocalizedName(), charge.posZ - 8.5, 10.5 - charge.posY);
			check(Math.abs(charge.posZ - 13.5) < SMALL && charge.posY == 10.5 && charge.motionZ == 0.5, "it should fly straight on in " + block.getLocalizedName());
			charge.setDead();
		}
		for (int z = 8; z < 16; z++) {
			world.setBlockState(new BlockPos(8, 10, z), Blocks.air.getDefaultState(), 2);
		}
		for (int y : new int[] {349, 350}) {
			EntityWindCharge high = charge(world, null, 8.5, y + 0.5, 8.5, 0.0, 0.0, 0.0);
			tick(high);
			check(high.isDead == (y == 350), "it should only burst from 30 blocks above the world on, not at " + y);
			high.setDead();
		}
		EntityZombie owner = new EntityZombie(world);
		EntityWindCharge left = charge(world, owner, 8.5, 10.5, 8.5, 0.0, 0.0, 0.1);
		tick(left);
		check(!left.isDead, "it should fly as long as its owner is there");
		owner.setDead();
		tick(left);
		check(left.isDead, "it should be gone with its owner");
	}

	/** Whoever it hits is hurt a little and pushed, but not everyone gets angry. It passes its owner at first. */
	private static void checkHits(final MinecraftServer server) {
		WorldServer world = world(server);
		StringBuilder results = new StringBuilder();
		for (EntityLivingBase victim : new EntityLivingBase[] {new EntityPig(world), new EntityZombie(world), new EntityPigZombie(world),
				new EntityEnderman(world)}) {
			EntityPig owner = new EntityPig(world);
			owner.setPosition(8.5, 10.0, 2.0);
			victim.setPosition(8.5, 10.0, 8.5);
			world.spawnEntityInWorld(victim);
			float health = victim.getHealth();
			EntityWindCharge charge = charge(world, owner, 8.5, 10.6, 6.5, 0.0, 0.0, 1.0);
			for (int tick = 0; tick < 4; tick++) {
				tick(charge);
			}
			check(charge.isDead, "it should hit the " + victim.getName());
			results.append(victim.getName()).append(' ').append(health - victim.getHealth()).append(' ').append(victim.getAITarget() == owner)
					.append(' ').append(victim.motionZ > 0.3).append("; ");
			victim.setDead();
		}
		LOGGER.info("Whom it hits, how much it hurts, whether they are angry, and whether they are pushed: {}", results);
		// The knockback of 1.8.9 comes on top. Zombies wear a natural armor that takes a part.
		check(results.toString().equals("Pig 1.0 true true; Zombie 0.92 false true; Zombie Pigman 0.92 true true; Enderman 1.0 true true; ")
				|| results.toString().matches("Pig 1\\.0 true true; Zombie 0\\.9\\d* false true; Zombie Pigman 0\\.9\\d* true true; Enderman 0\\.0 false false; "),
				"the hits did this: " + results);

		EntityPig thrower = new EntityPig(world);
		thrower.setPosition(8.5, 10.0, 8.5);
		world.spawnEntityInWorld(thrower);
		EntityWindCharge own = charge(world, thrower, 8.5, 10.5, 8.5, 0.0, 0.0, 0.2);
		for (int tick = 0; tick < 5; tick++) {
			tick(own);
		}
		check(!own.isDead && thrower.getHealth() == thrower.getMaxHealth(), "it should pass whoever throws it");
		own.setDead();
		// Once it has left them, it hits them too.
		EntityWindCharge returning = charge(world, thrower, 8.5, 10.5, 12.0, 0.0, 0.0, 0.0);
		tick(returning);
		returning.setMotion(0.0, 0.0, -1.0);
		for (int tick = 0; tick < 4; tick++) {
			tick(returning);
		}
		check(returning.isDead && thrower.getHealth() == thrower.getMaxHealth() - 1.0F, "it should hit them later on");
		thrower.setDead();
		EntityWindCharge still = charge(world, null, 8.5, 10.5, 10.5, 0.0, 0.0, 0.0);
		world.spawnEntityInWorld(still);
		EntityWindCharge passing = charge(world, null, 8.5, 10.5, 8.5, 0.0, 0.0, 1.0);
		for (int tick = 0; tick < 4; tick++) {
			tick(passing);
		}
		check(!still.isDead && !passing.isDead && passing.posZ == 12.5, "one should pass another one, but it is at " + passing.posZ);
		still.setDead();
	}

	/** A hit sends it where the player looks, faster and faster, but not right after it was thrown. */
	private static void checkReturning(final MinecraftServer server) {
		WorldServer world = world(server);
		EntityPlayerMP player = player(server);
		player.rotationYaw = 90.0F;
		player.rotationYawHead = 90.0F;
		player.rotationPitch = 0.0F;
		EntityWindCharge charge = charge(world, null, 8.5, 12.5, 8.5, 0.0, 0.0, 0.1);
		check(charge.getCollisionBorderSize() == 1.0F && charge.canBeCollidedWith(), "it should be easy to hit");
		for (int tick = 1; tick <= 5; tick++) {
			tick(charge);
			player.attackTargetEntityWithCurrentItem(charge);
			check(charge.motionX == 0.0 == tick < 5, "it should return from the fifth tick on, not in the " + tick + ".");
		}
		check(Math.abs(charge.motionX + 1.0) < SMALL && Math.abs(charge.motionZ) < SMALL && charge.getOwner() == player, "it should fly where the player looks, not "
				+ charge.motionX + " " + charge.motionZ);
		tick(charge);
		tick(charge);
		LOGGER.info("Two ticks after it was hit, it is {} fast", -charge.motionX);
		check(Math.abs(charge.motionX + 1.2) < SMALL, "it should get 0.1 faster in each tick, not to " + charge.motionX);
		check(!charge.attackEntityFrom(DamageSource.cactus, 5.0F) && !charge.isDead, "nothing else should do anything to it");
		charge.setDead();
		player.rotationYaw = 0.0F;
		player.rotationYawHead = 0.0F;
	}

	/** It pushes away from its center to the eyes, less far away, and through armor against explosions. */
	private static void checkPush(final MinecraftServer server) {
		WorldServer world = world(server);
		for (double distance : new double[] {0.5, 1.0, 2.0, 2.39, 2.41}) {
			for (float strength : new float[] {1.0F, 1.22F}) {
				EntityPig pig = pig(world, distance);
				burst(world, 1.2F, strength);
				double way = Math.sqrt(distance * distance + pig.getEyeHeight() * pig.getEyeHeight());
				double expected = distance > 2.4 ? 0.0 : distance / way * (1.0 - distance / 2.4) * strength;
				LOGGER.info("A burst {} away pushes a pig with {}", distance, pig.motionX);
				check(Math.abs(pig.motionX - expected) < 1.0E-5 && pig.motionY >= 0.0 && pig.getHealth() == pig.getMaxHealth(), "a burst " + distance
						+ " away should push with " + expected + ", not " + pig.motionX);
				pig.setDead();
			}
		}
		EntityPig far = pig(world, 5.0);
		burst(world, 3.0F, 1.0F);
		check(far.motionX > 0.1, "a larger burst should push further away");
		far.setDead();

		double plain = pushed(world, null);
		double half = pushed(world, null, armor(2));
		double all = pushed(world, null, armor(4), armor(4));
		BlockPos between = new BlockPos(9, 10, 8);
		double grass = pushed(world, Blocks.tallgrass.getDefaultState().withProperty(BlockTallGrass.TYPE, BlockTallGrass.EnumType.GRASS), armor(0));
		double wall = pushed(world, Blocks.stone.getDefaultState(), armor(0));
		world.setBlockToAir(between);
		LOGGER.info("It pushes with {}, {} with blast protection II, {} with twice IV, {} through grass, and {} through a wall", plain, half, all, grass, wall);
		check(plain > 0.1 && Math.abs(half - plain * 0.7) < 1.0E-5 && all == 0.0 && Math.abs(grass - plain) < 1.0E-5 && wall < plain * 0.8,
				"blast protection and walls should help, not like " + plain + " " + half + " " + all + " " + grass + " " + wall);
	}

	/** How far a burst pushes a zombie that wears {@code armor}, two blocks away behind {@code block}. */
	private static double pushed(final WorldServer world, final IBlockState block, final ItemStack... armor) {
		world.setBlockState(MOVED, block == null ? Blocks.air.getDefaultState() : block, 2);
		EntityZombie zombie = new EntityZombie(world);
		zombie.setPosition(CENTER.xCoord + 1.9, CENTER.yCoord - 0.5, CENTER.zCoord);
		for (int slot = 0; slot < armor.length; slot++) {
			zombie.setCurrentItemOrArmor(3 - slot, armor[slot]);
		}
		world.spawnEntityInWorld(zombie);
		burst(world, 1.2F, 1.22F);
		zombie.setDead();
		return zombie.motionX;
	}

	private static ItemStack armor(final int protection) {
		ItemStack stack = new ItemStack(Items.diamond_chestplate);
		if (protection > 0) {
			stack.addEnchantment(Enchantment.blastProtection, protection);
		}
		return stack;
	}

	private static EntityPig pig(final WorldServer world, final double distance) {
		EntityPig pig = new EntityPig(world);
		pig.setPosition(CENTER.xCoord + distance, CENTER.yCoord, CENTER.zCoord);
		world.spawnEntityInWorld(pig);
		return pig;
	}

	private static void burst(final WorldServer world, final float radius, final float strength) {
		new WindBurst(world, null, null, CENTER, radius).strength(strength).start("version-extra:entity.wind_charge.wind_burst", 1.0F);
	}

	/** What lies around stays there, and so do riders, but not what they ride. */
	private static void checkUnmoved(final MinecraftServer server) {
		WorldServer world = world(server);
		EntityPig rider = new EntityPig(world);
		EntityMinecartEmpty cart = new EntityMinecartEmpty(world);
		StringBuilder pushed = new StringBuilder();
		Entity[] entities = {new EntityItem(world, 0.0, 0.0, 0.0, new ItemStack(Items.apple)), new EntityArmorStand(world), cart, rider,
				new EntityTNTPrimed(world), new EntityWindCharge(world)};
		for (Entity entity : entities) {
			entity.setPosition(CENTER.xCoord + 1.0, CENTER.yCoord, CENTER.zCoord);
			entity.motionX = 0.0;
			entity.motionY = 0.0;
			world.spawnEntityInWorld(entity);
			if (entity == rider) {
				rider.mountEntity(cart);
			}
		}
		burst(world, 1.2F, 1.22F);
		for (Entity entity : entities) {
			pushed.append(entity.getClass().getSimpleName()).append(' ').append(String.format(Locale.ROOT, "%.2f", entity.motionX)).append("; ");
			entity.setDead();
		}
		LOGGER.info("How far a burst pushes other things: {}", pushed);
		check(pushed.toString().startsWith("EntityItem 0.00; EntityArmorStand 0.00; EntityMinecartEmpty 0.") && pushed.toString().contains("EntityPig 0.00; ")
				&& !pushed.toString().contains("EntityMinecartEmpty 0.00") && pushed.toString().contains("EntityTNTPrimed 0.71")
				&& !pushed.toString().contains("EntityWindCharge 0.00"), "a burst pushed " + pushed);
		EntityPlayerMP player = player(server);
		player.setPosition(CENTER.xCoord, CENTER.yCoord, CENTER.zCoord);
		new WindBurst(world, null, null, CENTER, 1.2F).softensFalls().start("version-extra:entity.wind_charge.wind_burst", 1.0F);
		check(SoftFalls.isActive(player) && SoftFalls.height(player) == CENTER.yCoord, "a player should fall as deep as from here");
		SoftFalls.end(player);
		player.setPositionAndUpdate(0.5, GROUND, 0.5);
	}

	private static void checkBlocks(final MinecraftServer server) {
		WorldServer world = world(server);
		StringBuilder results = new StringBuilder();
		// What moves would drop without something below it.
		BlockPos[] floor = {MOVED.down(), MOVED.east().down(), MOVED.east(3).down()};
		for (BlockPos pos : floor) {
			world.setBlockState(pos, Blocks.stone.getDefaultState(), 2);
		}
		IBlockState lever = Blocks.lever.getDefaultState().withProperty(BlockLever.FACING, BlockLever.EnumOrientation.UP_X);
		results.append("lever ").append(moved(world, lever, BlockLever.POWERED)).append(moved(world, lever.withProperty(BlockLever.POWERED, true), BlockLever.POWERED));
		for (Block button : new Block[] {Blocks.wooden_button, Blocks.stone_button}) {
			IBlockState state = button.getDefaultState().withProperty(BlockButton.FACING, EnumFacing.UP);
			results.append(" button ").append(moved(world, state, BlockButton.POWERED)).append(moved(world, state.withProperty(BlockButton.POWERED, true), BlockButton.POWERED));
		}
		for (Block door : new Block[] {Blocks.trapdoor, Blocks.iron_trapdoor}) {
			IBlockState state = door.getDefaultState().withProperty(BlockTrapDoor.FACING, EnumFacing.NORTH);
			results.append(" trapdoor ").append(moved(world, state, BlockTrapDoor.OPEN)).append(moved(world, state.withProperty(BlockTrapDoor.OPEN, true), BlockTrapDoor.OPEN));
		}
		IBlockState gate = Blocks.oak_fence_gate.getDefaultState();
		results.append(" gate ").append(moved(world, gate, BlockFenceGate.OPEN)).append(moved(world, gate.withProperty(BlockFenceGate.OPEN, true), BlockFenceGate.OPEN))
				.append(moved(world, gate.withProperty(BlockFenceGate.POWERED, true), BlockFenceGate.OPEN));
		for (Block door : new Block[] {Blocks.oak_door, Blocks.iron_door}) {
			IBlockState lower = door.getDefaultState().withProperty(BlockDoor.HALF, BlockDoor.EnumDoorHalf.LOWER);
			for (boolean isPowered : new boolean[] {false, true}) {
				world.setBlockState(MOVED.up(), door.getDefaultState().withProperty(BlockDoor.HALF, BlockDoor.EnumDoorHalf.UPPER)
						.withProperty(BlockDoor.POWERED, isPowered), 2);
				results.append(isPowered ? "" : " door ").append(moved(world, lower, BlockDoor.OPEN));
			}
			world.setBlockState(MOVED.up(), Blocks.air.getDefaultState(), 2);
		}
		world.setBlockState(MOVED.east(), Blocks.redstone_block.getDefaultState(), 2);
		results.append(" powered trapdoor ").append(moved(world, Blocks.trapdoor.getDefaultState(), BlockTrapDoor.OPEN));
		world.setBlockState(MOVED.east(), Blocks.air.getDefaultState(), 2);
		// So small a burst only reaches the block next to it.
		for (BlockPos lower : new BlockPos[] {MOVED, MOVED.down()}) {
			IBlockState door = Blocks.oak_door.getDefaultState();
			world.setBlockState(lower.down(), Blocks.stone.getDefaultState(), 2);
			world.setBlockState(lower, door.withProperty(BlockDoor.HALF, BlockDoor.EnumDoorHalf.LOWER), 2);
			world.setBlockState(lower.up(), door.withProperty(BlockDoor.HALF, BlockDoor.EnumDoorHalf.UPPER), 2);
			burst(world, 0.5F, 1.0F);
			results.append(lower.equals(MOVED) ? " lower half " : " upper half ").append(world.getBlockState(lower).getValue(BlockDoor.OPEN) ? "+" : ".");
			world.setBlockState(lower.up(), Blocks.air.getDefaultState(), 2);
			world.setBlockState(lower, Blocks.air.getDefaultState(), 2);
		}
		world.setBlockState(MOVED.down(2), Blocks.air.getDefaultState(), 2);
		LOGGER.info("What a burst moves, from off or closed, from on or open, and with power: {}", results);
		check(results.toString().equals("lever +- button +. button +. trapdoor +- trapdoor .. gate +-. door +. door .. powered trapdoor . lower half + upper half ."),
				"a burst moved " + results);
		// It breaks nothing, and does not reach far.
		world.setBlockState(MOVED, Blocks.glass_pane.getDefaultState(), 2);
		world.setBlockState(MOVED.east(3), lever, 2);
		burst(world, 1.2F, 1.0F);
		check(world.getBlockState(MOVED).getBlock() == Blocks.glass_pane && !world.getBlockState(MOVED.east(3)).getValue(BlockLever.POWERED), "a burst should"
				+ " neither break glass nor reach four blocks");
		world.setBlockState(MOVED, Blocks.bedrock.getDefaultState(), 2);
		world.setBlockState(MOVED.east(), lever, 2);
		burst(world, 1.2F, 1.0F);
		check(!world.getBlockState(MOVED.east()).getValue(BlockLever.POWERED), "it should not get through bedrock");
		for (BlockPos pos : new BlockPos[] {MOVED, MOVED.east(), MOVED.east(3)}) {
			world.setBlockState(pos, Blocks.air.getDefaultState(), 2);
			world.setBlockState(pos.down(), Blocks.air.getDefaultState(), 2);
		}
		// Amethyst rings when it hits it, as with everything else that flies.
		EntityWindCharge charge = charge(world, null, 8.5, 10.5, 8.5, 1.0, 0.0, 0.0);
		world.setBlockState(MOVED, ExtraBlocks.AMETHYST_BLOCK.getDefaultState(), 2);
		tick(charge);
		check(charge.isDead && Math.abs(charge.posX - 9.0) < SMALL, "it should stop at the block that it hits, not at " + charge.posX);
		world.setBlockState(MOVED, Blocks.air.getDefaultState(), 2);
	}

	/** Whether a burst turns the {@code property} of the block on (+), off (-), or leaves it (.). */
	private static String moved(final WorldServer world, final IBlockState state, final PropertyBool property) {
		world.setBlockState(MOVED, state, 2);
		burst(world, 1.2F, 1.0F);
		boolean isOn = world.getBlockState(MOVED).getValue(property);
		world.setBlockState(MOVED, Blocks.air.getDefaultState(), 2);
		return isOn == state.getValue(property) ? "." : isOn ? "+" : "-";
	}

	private static void checkDispenser(final MinecraftServer server) {
		WorldServer world = world(server);
		world.setBlockState(DISPENSER, Blocks.dispenser.getDefaultState().withProperty(BlockDispenser.FACING, EnumFacing.WEST));
		TileEntityDispenser dispenser = (TileEntityDispenser) world.getTileEntity(DISPENSER);
		dispenser.setInventorySlotContents(4, new ItemStack(ExtraItems.WIND_CHARGE, 2));
		Blocks.dispenser.updateTick(world, DISPENSER, world.getBlockState(DISPENSER), world.rand);
		List<EntityWindCharge> charges = charges(world);
		check(charges.size() == 1 && dispenser.getStackInSlot(4).stackSize == 1, "a dispenser should shoot one, not " + charges);
		EntityWindCharge charge = charges.get(0);
		LOGGER.info("A dispenser shoots one at {}, {} with {}, {}", charge.posX, charge.posY, charge.motionX, charge.motionY);
		check(charge.posX == 5.5 && charge.posY == 4.5 && Math.abs(charge.motionX + 1.0) < 0.115 && Math.abs(charge.motionY) < 0.115 && charge.getOwner() == null,
				"it should start a block ahead and be a block per tick fast, not " + charge.posX + " " + charge.motionX);
		charge.setDead();
		dispenser.clear();
		world.setBlockToAir(DISPENSER);
	}

	private static void checkSaved(final MinecraftServer server) {
		WorldServer world = world(server);
		EntityPlayerMP player = player(server);
		EntityWindCharge charge = charge(world, player, 8.5, 12.5, 8.5, 0.0, 0.0, 0.5);
		for (int tick = 0; tick < 5; tick++) {
			tick(charge);
		}
		charge.hitByEntity(player);
		NBTTagCompound saved = new NBTTagCompound();
		charge.writeToNBT(saved);
		charge.setDead();
		EntityWindCharge read = new EntityWindCharge(world);
		read.readFromNBT(saved);
		check(read.getOwner() == player && read.motionZ == charge.motionZ, "a world should keep whose it is and how it flies");
		tick(read);
		check(Math.abs(read.motionZ - charge.motionZ * 1.1) < SMALL, "and that it gets faster, not " + read.motionZ);
		saved.setString("Owner", "nobody");
		read.readFromNBT(saved);
		check(read.getOwner() == null, "it should not mind an owner that makes no sense");
	}

	private static EntityWindCharge charge(final World world, final EntityLivingBase owner, final double x, final double y, final double z,
			final double motionX, final double motionY, final double motionZ) {
		EntityWindCharge charge = new EntityWindCharge(world, owner, x, y, z);
		charge.setMotion(motionX, motionY, motionZ);
		return charge;
	}

	/** What the world does with an entity in each tick. */
	private static void tick(final Entity entity) {
		entity.ticksExisted++;
		entity.onUpdate();
	}

	/** A player who throws one at the ground flies up, and lands without being hurt. */
	private static void checkJump(final ClientGameTestContext context) {
		context.runOnServer(server -> player(server).setPositionAndUpdate(0.5, GROUND, 0.5));
		TestWorld.waitForAnswer(context, 45);
		double expected = 0.0;
		// Whoever stands is always about to fall a little.
		for (double motion = (1.0 - 0.25 / 2.4) * 1.22 - 0.08 * 0.98; motion > 0.0; motion = (motion - 0.08) * 0.98F) {
			expected += motion;
		}
		HighestPoint point = HighestPoint.start();
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			world(server).spawnEntityInWorld(charge(world(server), player, player.posX, player.posY + 1.0, player.posZ, 0.0, -1.5, 0.0));
		});
		TestWorld.waitForAnswer(context, 70);
		double highest = point.end() - GROUND;
		String end = context.computeOnServer(server -> player(server).getHealth() + " " + SoftFalls.isActive(player(server)));
		LOGGER.info("A wind charge throws the player {} up, and {} are expected; health after landing, and whether the next fall is soft too: {}",
				highest, expected, end);
		check(expected > 6.0 && Math.abs(highest - expected) < 0.01, "it should throw the player " + expected + " up, not " + highest);
		check(end.equals("20.0 false"), "the fall should not hurt, and the next one be a normal one, not " + end);
	}

	/** The heights of the player above the ground in the ticks after {@code start}. */
	private static List<String> flight(final ClientGameTestContext context, final Consumer<MinecraftServer> start) {
		return TickLog.of(context, 70, start, server -> String.valueOf(player(server).posY - GROUND));
	}

	/** Whoever still stands after the time that a push off the ground takes was not pushed off it. */
	private static void checkWaiting(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		player.onGround = true;
		SoftFalls.start(player, player.posY);
		int ticks = 0;
		for (; SoftFalls.isActive(player) && ticks < 100; ticks++) {
			new SoftFalls().onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, player));
		}
		check(ticks == 40, "a soft fall should wait on the ground for 40 ticks, not " + ticks);
		// Until then, only a landing that hurts ends it.
		for (double height : new double[] {3.0, 4.0}) {
			SoftFalls.start(player, player.posY + height);
			LivingFallEvent fall = new LivingFallEvent(player, 10.0F, 1.0F);
			new SoftFalls().onFall(fall);
			check(fall.distance == (float) height && SoftFalls.isActive(player) == (height == 3.0),
					"after " + height + " blocks, it is " + (SoftFalls.isActive(player) ? "active" : "over") + ", and the fall is " + fall.distance);
			SoftFalls.end(player);
		}
	}

	/** Whoever lands deeper is hurt as much as from where the wind pushed them, and as from the top if TNT did it. */
	private static void checkFall(final ClientGameTestContext context) {
		StringBuilder hurt = new StringBuilder();
		for (String kind : new String[] {"wind", "TNT", "none"}) {
			context.runOnServer(server -> {
				world(server).setBlockState(new BlockPos(3, 13, 0), Blocks.stone.getDefaultState());
				player(server).setHealth(20.0F);
				player(server).setPositionAndUpdate(3.5, 14.0, 0.5);
			});
			TestWorld.waitForAnswer(context, 45);
			context.runOnServer(server -> {
				EntityPlayerMP player = player(server);
				if (!kind.equals("none")) {
					new WindBurst(world(server), null, null, player.getPositionVector(), 1.2F).softensFalls().start("version-extra:entity.wind_charge.wind_burst", 1.0F);
				}
				world(server).setBlockToAir(new BlockPos(3, 13, 0));
			});
			if (kind.equals("TNT")) {
				TestWorld.waitForAnswer(context, 5);
				context.runOnServer(server -> {
					check(!player(server).onGround, "the player should be in the air by now");
					Explosion explosion = new Explosion(world(server), null, 0.0, 0.0, 0.0, 1.0F, Collections.emptyList());
					ForgeEventFactory.onExplosionDetonate(world(server), explosion, new ArrayList<>(Collections.singletonList(player(server))), 2.0);
				});
			}
			TestWorld.waitForAnswer(context, 70);
			hurt.append(kind).append(' ').append(context.<Integer>computeOnServer(server -> Math.round(20.0F - player(server).getHealth()))).append(' ');
		}
		LOGGER.info("How much a fall of ten blocks hurts after each: {}", hurt);
		// TNT only ends the waiting, so the wind still counts until the ground is touched.
		check(hurt.toString().equals("wind 7 TNT 7 none 7 "), "a fall of ten blocks should hurt by 7, not " + hurt);
		check(context.<Boolean>computeOnServer(server -> !SoftFalls.isActive(player(server))), "it should be over after that");
		context.runOnServer(server -> player(server).setHealth(20.0F));
	}

	private static void checkLooks(final ClientGameTestContext context) {
		context.runOnServer(server -> player(server).setPositionAndUpdate(0.5, GROUND, 0.5));
		TestWorld.waitForAnswer(context, 5);
		int id = context.computeOnServer(server -> {
			EntityWindCharge charge = charge(world(server), null, 0.5, GROUND + 2.0, 3.0, 0.0, 0.0, 0.02);
			world(server).spawnEntityInWorld(charge);
			return charge.getEntityId();
		});
		context.waitFor("the wind charge", client -> client.theWorld.getEntityByID(id) != null && client.theWorld.getEntityByID(id).ticksExisted > 5);
		context.runOnClient(client -> {
			Entity charge = client.theWorld.getEntityByID(id);
			check(charge instanceof EntityWindCharge && charge.getName().equals("Wind Charge"), "the client should know it, not as " + charge.getName());
			check(charge.motionZ == 0.02, "and how it flies, not with " + charge.motionZ);
			List<String> textures = DrawnTextures.of(() -> client.getRenderManager().renderEntityWithPosYaw(charge, 0.0, 0.0, 0.0, 0.0F, 1.0F));
			check(textures.contains("textures/entity/projectiles/wind_charge.png"), "it should have its own texture, not " + textures);
			charge.ticksExisted = 1;
			check(!charge.isInRangeToRender3d(charge.posX, charge.posY, charge.posZ - 3.0) && charge.isInRangeToRender3d(charge.posX, charge.posY, charge.posZ - 4.0),
					"right after the throw, it should only be seen from further away");
			charge.ticksExisted = 6;
			check(charge.isInRangeToRender3d(charge.posX, charge.posY, charge.posZ - 1.0) && charge.isInRangeToRender3d(charge.posX, charge.posY, charge.posZ - 79.0)
					&& !charge.isInRangeToRender3d(charge.posX, charge.posY, charge.posZ - 81.0), "later, up to 80 blocks");
		});
		context.takeScreenshot("version-extra-wind-charge");
		context.runOnServer(server -> world(server).getEntityByID(id).setDead());
		TestWorld.waitForAnswer(context, 30);
		PlayedSounds.take(context);
		int[] gusts = new int[2];
		for (int kind = 0; kind < 2; kind++) {
			float radius = kind == 0 ? 1.2F : 3.0F;
			context.runOnClient(client -> client.effectRenderer.clearEffects(client.theWorld));
			context.runOnServer(server -> new WindBurst(world(server), null, null, new Vec3(0.5, GROUND + 2.0, 5.5), radius)
					.start("version-extra:entity." + (radius < 2.0F ? "wind_charge" : "breeze") + ".wind_burst", 4.0F));
			TestWorld.waitForServer(context, 2);
			for (int tick = 0; tick < 12; tick++) {
				context.waitTick();
				gusts[kind] = Math.max(gusts[kind], context.<Integer>computeOnClient(client -> Integer.parseInt(client.effectRenderer.getStatistics().trim())));
				if (tick == 5) {
					context.takeScreenshot("version-extra-wind-burst-" + kind);
				}
			}
			context.waitTicks(25);
		}
		String sounds = PlayedSounds.takeNames(context, "entity.");
		LOGGER.info("Most gusts at once: {} and {}, heard {}", gusts[0], gusts[1], sounds);
		check(gusts[0] >= 6 && gusts[0] <= 7 && gusts[1] >= 24 && gusts[1] <= 25, "there should be 6 and 24 gusts, not " + gusts[0] + " and " + gusts[1]);
		check(sounds.equals("wind_charge.wind_burst breeze.wind_burst"), "the bursts should be heard, not " + sounds);
		check(context.<String>computeOnClient(client -> client.effectRenderer.getStatistics().trim()).equals("0"), "the gusts should be gone");
	}
}
