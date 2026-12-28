package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.HeldPlaces.display;
import static com.urntt.versionextra.gametest.TestWorld.GROUND;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.client.item.FrameTime;
import com.urntt.versionextra.client.trident.SpinLayer;
import com.urntt.versionextra.enchantment.ExtraEnchantment;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.mixin.entity.EntityAccessor;
import com.urntt.versionextra.trident.EntityTrident;
import com.urntt.versionextra.trident.SpinAttack;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S2BPacketChangeGameState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings.GameType;
import org.lwjgl.util.vector.Matrix4f;

/** Checks tridents: how they stab, fly, and come back, what their enchantments do, and how they look. */
final class VersionExtraTridentGameTest implements ClientGameTest {
	private static final double HEALTH = 1000.0;
	private static final float SCALE = 0.0625F;
	private static final float PRECISION = 1.0E-4F;
	private static final int ALL_TICKS = 72000;
	/** What the game tells clients with the strength of the rain. */
	private static final int RAIN_STRENGTH = 7;
	/** How far a throw can miss in each direction, for each block that it flies in a tick. */
	private static final double DEVIATION = 0.0172275;
	/** High above the ground, where nothing is in the way. */
	private static final double SKY = 60.0;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraTridentGameTest::checkStabs);
		context.runOnServer(VersionExtraTridentGameTest::checkWear);
		context.runOnServer(VersionExtraTridentGameTest::checkThrows);
		context.runOnServer(VersionExtraTridentGameTest::checkFlight);
		context.runOnServer(VersionExtraTridentGameTest::checkHits);
		context.runOnServer(VersionExtraTridentGameTest::checkInGround);
		context.runOnServer(VersionExtraTridentGameTest::checkLoyalty);
		context.runOnServer(VersionExtraTridentGameTest::checkChanneling);
		context.runOnServer(VersionExtraTridentGameTest::checkSaved);
		context.runOnServer(VersionExtraTridentGameTest::checkEnchantments);
		checkUse(context);
		checkReturnOnClient(context);
		checkRiptide(context);
		checkSpinHits(context);
		checkSpinEnds(context);
		checkLooks(context);
		checkSpinLooks(context);
		context.leaveWorld();
	}

	private static ItemStack trident(final Object... enchantments) {
		ItemStack trident = new ItemStack(ExtraItems.TRIDENT);
		for (int index = 0; index < enchantments.length; index += 2) {
			trident.addEnchantment((Enchantment) enchantments[index], (int) enchantments[index + 1]);
		}
		return trident;
	}

	private static <T extends EntityLiving> T put(final T mob, final double x, final double y, final double z) {
		mob.setPosition(x, y, z);
		mob.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(HEALTH);
		mob.setHealth((float) HEALTH);
		mob.worldObj.spawnEntityInWorld(mob);
		return mob;
	}

	private static double hurt(final EntityLivingBase entity) {
		return Math.round((entity.getMaxHealth() - entity.getHealth()) * 10.0F) / 10.0;
	}

	/** Lets {@code player} hit {@code target} with {@code trident}. */
	private static double stab(final EntityPlayerMP player, final EntityLiving target, final ItemStack trident) {
		player.inventory.setInventorySlotContents(player.inventory.currentItem, trident);
		player.getAttributeMap().applyAttributeModifiers(trident.getAttributeModifiers());
		boolean wasOnGround = player.onGround;
		player.onGround = true;
		player.attackTargetEntityWithCurrentItem(target);
		player.onGround = wasOnGround;
		player.getAttributeMap().removeAttributeModifiers(trident.getAttributeModifiers());
		player.inventory.clear();
		double hurt = hurt(target);
		target.setDead();
		return hurt;
	}

	/** Only what lives in water is impaled. */
	private static void checkStabs(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		WorldServer world = world(server);
		StringBuilder results = new StringBuilder();
		for (int level : new int[] {0, 1, 5}) {
			for (EntityLiving target : new EntityLiving[] {new EntityPig(world), new EntitySquid(world), new EntityGuardian(world)}) {
				results.append(stab(player, put(target, 0.5, SKY, 2.5), level == 0 ? trident() : trident(ExtraEnchantment.IMPALING, level))).append(' ');
			}
		}
		LOGGER.info("What tridents do to a pig, a squid, and a guardian with no, one, and five levels of Impaling: {}", results);
		check(results.toString().equals("9.0 9.0 9.0 9.0 11.5 11.5 9.0 21.5 21.5 "), "tridents should not hurt by " + results);
	}

	private static void checkWear(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		check(ExtraItems.TRIDENT.getMaxDamage() == 250 && ExtraItems.TRIDENT.getItemStackLimit() == 1 && ExtraItems.TRIDENT.getItemEnchantability() == 1
				&& ExtraItems.TRIDENT.getRarity(trident()) == EnumRarity.RARE && !ExtraItems.TRIDENT.getIsRepairable(trident(), new ItemStack(Items.iron_ingot)),
				"it should be a rare weapon for 250 hits that is hard to enchant, and nothing should repair it");
		ItemStack worn = trident();
		stab(player, put(new EntityPig(world(server)), 0.5, SKY, 2.5), worn);
		int hit = worn.getItemDamage();
		BlockPos block = new BlockPos(2, GROUND - 1, 0);
		worn.onBlockDestroyed(world(server), Blocks.dirt, block, player);
		int dug = worn.getItemDamage() - hit;
		worn.onBlockDestroyed(world(server), Blocks.tallgrass, block, player);
		check(hit == 1 && dug == 2 && worn.getItemDamage() == 3, "a hit should wear it by 1 and a block by 2, not " + hit + " and " + dug);
		player.inventory.setInventorySlotContents(player.inventory.currentItem, worn);
		player.theItemInWorldManager.setGameType(GameType.CREATIVE);
		IBlockState before = world(server).getBlockState(block);
		player.theItemInWorldManager.onBlockClicked(block, EnumFacing.UP);
		check(world(server).getBlockState(block) == before && before.getBlock() != Blocks.air, "in creative mode, it should not break blocks");
		player.theItemInWorldManager.setGameType(GameType.SURVIVAL);
		player.inventory.clear();
	}

	/** Uses {@code trident} for {@code ticks}, lets go, and takes what flies then out of the world. */
	private static EntityTrident launch(final EntityPlayerMP player, final ItemStack trident, final int ticks) {
		player.inventory.setInventorySlotContents(player.inventory.currentItem, trident);
		trident.useItemRightClick(player.worldObj, player);
		if (!player.isUsingItem()) {
			return null;
		}
		player.clearItemInUse();
		trident.getItem().onPlayerStoppedUsing(trident, player.worldObj, player, ALL_TICKS - ticks);
		List<EntityTrident> flying = flying(player.mcServer);
		check(flying.size() <= 1, "it should throw one");
		flying.forEach(Entity::setDead);
		return flying.isEmpty() ? null : flying.get(0);
	}

	private static List<EntityTrident> flying(final MinecraftServer server) {
		return world(server).loadedEntityList.stream().filter(entity -> entity instanceof EntityTrident && entity.isEntityAlive())
				.map(entity -> (EntityTrident) entity).collect(Collectors.toList());
	}

	private static ItemStack item(final EntityTrident trident) {
		return (ItemStack) Internals.get(trident, EntityTrident.class, "item");
	}

	private static void checkThrows(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		for (float[] look : new float[][] {{0.0F, 0.0F}, {70.0F, 35.0F}, {-160.0F, -80.0F}}) {
			player.rotationYaw = look[0];
			player.rotationPitch = look[1];
			ItemStack held = trident(ExtraEnchantment.IMPALING, 2);
			EntityTrident thrown = launch(player, held, 10);
			check(thrown != null && player.getHeldItem() == null, "after 10 ticks, it should leave the hand");
			check(item(thrown).getItemDamage() == 1 && ExtraEnchantment.IMPALING.level(item(thrown)) == 2 && item(thrown).stackSize == 1 && thrown.canBePickedUp == 1
					&& thrown.shootingEntity == player, "it should be the player's own, a bit worn");
			check(thrown.posX == player.posX && Math.abs(thrown.posY - (player.posY + player.getEyeHeight() - 0.1)) < 1.0E-6 && thrown.posZ == player.posZ,
					"it should start below the eyes, not at " + thrown.getPositionVector());
			Vec3 view = new Vec3(-Math.sin(Math.toRadians(look[0])) * Math.cos(Math.toRadians(look[1])), -Math.sin(Math.toRadians(look[1])),
					Math.cos(Math.toRadians(look[0])) * Math.cos(Math.toRadians(look[1])));
			Vec3 missed = new Vec3(thrown.motionX - view.xCoord * 2.5, thrown.motionY - view.yCoord * 2.5, thrown.motionZ - view.zCoord * 2.5);
			check(Math.max(Math.abs(missed.xCoord), Math.max(Math.abs(missed.yCoord), Math.abs(missed.zCoord))) <= DEVIATION * 2.5 + 1.0E-3,
					"it should fly at 2.5 to where the player looks, but misses that by " + missed);
		}
		player.rotationYaw = 0.0F;
		player.rotationPitch = 0.0F;
		check(launch(player, trident(), 9) == null && player.getHeldItem() != null, "9 ticks should not be enough");
		ItemStack last = trident();
		last.setItemDamage(249);
		EntityTrident almost = launch(player, last, 20);
		check(almost != null && item(almost).getItemDamage() == 250, "it should be thrown once more");
		check(launch(player, item(almost), 20) == null && player.getHeldItem() != null, "one that would break should stay in the hand");
		player.theItemInWorldManager.setGameType(GameType.CREATIVE);
		ItemStack kept = trident();
		EntityTrident copy = launch(player, kept, 20);
		check(copy != null && copy.canBePickedUp == 2 && player.getHeldItem() == kept && kept.stackSize == 1 && kept.getItemDamage() == 0,
				"in creative mode, it should stay in the hand");
		player.theItemInWorldManager.setGameType(GameType.SURVIVAL);
		player.inventory.clear();
	}

	/** Puts one that {@code owner} threw into the world. */
	private static EntityTrident fly(final MinecraftServer server, final EntityLivingBase owner, final ItemStack stack, final double y, final double z,
			final double speed) {
		EntityTrident trident = new EntityTrident(world(server));
		NBTTagCompound saved = new NBTTagCompound();
		trident.writeToNBT(saved);
		saved.setTag("item", stack.writeToNBT(new NBTTagCompound()));
		saved.setByte("pickup", (byte) 1);
		if (owner != null) {
			saved.setString("Owner", owner.getUniqueID().toString());
			saved.setBoolean("LeftOwner", true);
		}
		trident.readFromNBT(saved);
		trident.setPosition(0.5, y, z);
		trident.motionX = 0.0;
		trident.motionY = 0.0;
		trident.motionZ = speed;
		world(server).spawnEntityInWorld(trident);
		return trident;
	}

	/** In the air it is slowed down after it moved and in water before, and it always falls at the end. */
	private static void checkFlight(final MinecraftServer server) {
		EntityTrident trident = fly(server, null, trident(), SKY, 0.5, 1.0);
		double z = 0.5;
		double y = SKY;
		double speed = 1.0;
		double fall = 0.0;
		for (int tick = 0; tick < 20; tick++) {
			trident.onUpdate();
			z += speed;
			y += fall;
			speed *= 0.99F;
			fall = fall * 0.99F - 0.05F;
		}
		LOGGER.info("After 20 ticks in the air, a trident is at {} {} instead of {} {}", trident.posY, trident.posZ, y, z);
		check(Math.abs(trident.posY - y) < 1.0E-6 && Math.abs(trident.posZ - z) < 1.0E-6, "it should not fly like that");
		check(Math.abs(MathHelper.wrapAngleTo180_float(trident.rotationYaw)) < 1.0F && trident.rotationPitch < -10.0F && trident.rotationPitch > -45.0F,
				"it should turn to where it flies: " + trident.rotationYaw + " " + trident.rotationPitch);
		trident.setDead();
		BlockPos first = new BlockPos(0, (int) SKY, 0);
		for (BlockPos pos : BlockPos.getAllInBox(first.add(-1, -2, -1), first.add(1, 2, 8))) {
			boolean isEdge = pos.getX() != 0 || pos.getZ() == -1 || pos.getZ() == 8 || pos.getY() == (int) SKY - 2;
			world(server).setBlockState(pos, (isEdge ? Blocks.glass : Blocks.water).getDefaultState(), 2);
		}
		EntityTrident swimming = fly(server, null, trident(), SKY + 1.5, 1.5, 1.0);
		swimming.onUpdate();
		swimming.onUpdate();
		LOGGER.info("In water, it is at {} after two ticks and has a speed of {} {}", swimming.posZ, swimming.motionY, swimming.motionZ);
		check(Math.abs(swimming.posZ - 3.49) < 1.0E-6 && Math.abs(swimming.motionZ - 0.9801) < 1.0E-6 && Math.abs(swimming.motionY + 0.0995) < 1.0E-6,
				"water should hardly slow it down");
		swimming.setDead();
		for (BlockPos pos : BlockPos.getAllInBox(first.add(-1, -2, -1), first.add(1, 2, 8))) {
			world(server).setBlockState(pos, Blocks.air.getDefaultState(), 2);
		}
	}

	/** It hurts only the first one it meets, and falls down there. */
	private static void checkHits(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		EntityPig pig = put(new EntityPig(world(server)), 0.5, SKY - 0.4, 3.0);
		EntityPig behind = put(new EntityPig(world(server)), 0.5, SKY - 0.4, 5.0);
		EntityTrident trident = fly(server, player, trident(), SKY, 0.5, 8.0);
		trident.onUpdate();
		LOGGER.info("A trident hurt a pig by {}, flies at {} {} at {} and is turned by {}", hurt(pig), trident.motionY, trident.motionZ, trident.posZ, trident.rotationYaw);
		check(hurt(pig) == 8.0 && hurt(behind) == 0.0 && Math.abs(trident.motionZ + 0.0792) < 1.0E-6 && Math.abs(trident.motionY + 0.05) < 1.0E-6
				&& Math.abs(trident.posZ - 2.55) < 0.01 && Math.abs(trident.rotationYaw) >= 170.0F && Math.abs(trident.rotationYaw) <= 190.0F && trident.isEntityAlive()
				&& pig.getLastAttacker() == null && pig.getAITarget() == player, "it should hurt the first pig by 8 and fall back");
		pig.hurtResistantTime = 0;
		trident.setPosition(0.5, SKY, 2.0);
		trident.motionZ = 8.0;
		trident.onUpdate();
		check(hurt(pig) == 8.0 && trident.posZ == 10.0, "it should not hurt twice");
		trident.setDead();
		pig.setDead();
		behind.setDead();
		EntitySquid squid = put(new EntitySquid(world(server)), 0.5, SKY - 0.4, 3.0);
		EntityTrident impaling = fly(server, player, trident(ExtraEnchantment.IMPALING, 3), SKY, 0.5, 8.0);
		impaling.onUpdate();
		check(hurt(squid) == 15.5, "a trident with Impaling III should hurt a squid by 15.5, not " + hurt(squid));
		impaling.setDead();
		squid.setDead();
		EntityEnderman enderman = put(new EntityEnderman(world(server)), 0.5, SKY - 1.0, 3.0);
		EntityTrident useless = fly(server, player, trident(), SKY, 0.5, 8.0);
		useless.onUpdate();
		check(hurt(enderman) == 0.0 && Math.abs(useless.motionZ - 7.92) < 1.0E-5, "it should not fall off endermen, who are gone: " + useless.motionZ);
		enderman.setDead();
		useless.setDead();
		EntityZombie zombie = put(new EntityZombie(world(server)), 0.5, SKY - 1.0, 3.0);
		ItemStack thorns = new ItemStack(Items.diamond_chestplate);
		thorns.addEnchantment(Enchantment.thorns, 100);
		zombie.setCurrentItemOrArmor(3, thorns);
		player.hurtResistantTime = 0;
		float health = player.getHealth();
		EntityTrident pricked = fly(server, player, trident(), SKY, 0.5, 8.0);
		pricked.onUpdate();
		check(player.getHealth() < health, "thorns should hurt the one who threw it");
		player.setHealth(player.getMaxHealth());
		pricked.setDead();
		zombie.setDead();
	}

	/** It sticks in a block until that is gone, for a minute unless it would come back, and only its owner can take it. */
	private static void checkInGround(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		BlockPos wall = new BlockPos(0, (int) SKY, 5);
		world(server).setBlockState(wall, Blocks.stone.getDefaultState());
		EntityTrident trident = fly(server, player, trident(), SKY + 0.5, 0.5, 8.0);
		trident.onUpdate();
		check(trident.posZ == 5.0 - 0.05F && trident.motionZ == 0.0 && trident.arrowShake == 7, "it should stick in the wall, not at " + trident.posZ);
		trident.onCollideWithPlayer(player);
		check(trident.isEntityAlive(), "nobody should take it while it shakes");
		for (int tick = 0; tick < 10; tick++) {
			trident.onUpdate();
		}
		check(trident.posZ == 5.0 - 0.05F && trident.motionY == 0.0, "it should stay there");
		world(server).setBlockToAir(wall);
		trident.onUpdate();
		trident.onUpdate();
		check(trident.motionY < 0.0, "it should fall once the wall is gone");
		trident.setDead();

		world(server).setBlockState(wall, Blocks.stone.getDefaultState());
		List<Integer> lives = new ArrayList<>();
		for (int loyalty : new int[] {0, 1}) {
			EntityTrident left = fly(server, null, loyalty == 0 ? trident() : trident(ExtraEnchantment.LOYALTY, loyalty), SKY + 0.5, 0.5, 8.0);
			int ticks = 0;
			while (left.isEntityAlive() && ticks < 1300) {
				left.onUpdate();
				ticks++;
			}
			lives.add(ticks);
			left.setDead();
		}
		LOGGER.info("For how many ticks a trident without and with Loyalty sticks: {}", lives);
		check(lives.equals(Arrays.asList(1201, 1300)), "it should not stay for " + lives + " ticks");

		StringBuilder taken = new StringBuilder();
		EntityPig other = put(new EntityPig(world(server)), 0.5, SKY, 20.0);
		for (EntityLivingBase owner : new EntityLivingBase[] {player, other, null}) {
			EntityTrident left = fly(server, owner, trident(ExtraEnchantment.IMPALING, 1), SKY + 0.5, 0.5, 8.0);
			for (int tick = 0; tick < 9; tick++) {
				left.onUpdate();
			}
			left.onCollideWithPlayer(player);
			boolean isTaken = !left.isEntityAlive();
			taken.append(isTaken).append(' ');
			check(isTaken == (player.inventory.getStackInSlot(0) != null && ExtraEnchantment.IMPALING.level(player.inventory.getStackInSlot(0)) == 1),
					"who takes it should get the same one");
			left.setDead();
			player.inventory.clear();
		}
		check(taken.toString().equals("true false true "), "the owner or anyone if there is none should be able to take it, not " + taken);
		other.setDead();
		world(server).setBlockToAir(wall);
	}

	/** It comes back through walls once it hit something, the faster the higher the level. */
	private static void checkLoyalty(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		player.setPositionAndRotation(0.5, SKY - 0.62, 0.5, 0.0F, 0.0F);
		for (int z : new int[] {5, 12}) {
			world(server).setBlockState(new BlockPos(0, (int) SKY + 1, z), Blocks.stone.getDefaultState());
		}
		List<Integer> returns = new ArrayList<>();
		for (int level = 1; level <= 3; level++) {
			EntityTrident trident = fly(server, player, trident(ExtraEnchantment.LOYALTY, level), SKY + 1.5, 6.5, 8.0);
			int ticks = 0;
			while (trident.isEntityAlive() && ticks < 200) {
				trident.onUpdate();
				if (trident.getEntityBoundingBox().intersectsWith(player.getEntityBoundingBox().expand(1.0, 0.5, 1.0))) {
					trident.onCollideWithPlayer(player);
				}
				ticks++;
			}
			returns.add(ticks);
			ItemStack back = player.inventory.getStackInSlot(0);
			check(back != null && ExtraEnchantment.LOYALTY.level(back) == level, "level " + level + " should come back to the player");
			player.inventory.clear();
		}
		LOGGER.info("After how many ticks each level of Loyalty brings a trident back from 11.5 blocks away: {}", returns);
		// 26.4.1's formulas give the same numbers.
		check(returns.equals(expectedReturns()), "it should come back after " + expectedReturns() + " ticks, not " + returns);
		EntityTrident waiting = fly(server, player, trident(ExtraEnchantment.LOYALTY, 1), SKY + 1.5, 6.5, 8.0);
		for (int tick = 0; tick < 6; tick++) {
			waiting.onUpdate();
		}
		check(!waiting.noClip, "it should wait for a moment first");
		player.setHealth(0.0F);
		waiting.onUpdate();
		player.setHealth(player.getMaxHealth());
		List<EntityItem> dropped = world(server).getEntitiesWithinAABB(EntityItem.class, waiting.getEntityBoundingBox().expand(1.0, 1.0, 1.0));
		check(!waiting.isEntityAlive() && dropped.size() == 1 && ExtraEnchantment.LOYALTY.level(dropped.get(0).getEntityItem()) == 1,
				"it should drop if its owner is dead");
		dropped.forEach(Entity::setDead);
		for (int z : new int[] {5, 12}) {
			world(server).setBlockToAir(new BlockPos(0, (int) SKY + 1, z));
		}
		player.setPositionAndRotation(0.5, GROUND, 0.5, 0.0F, 0.0F);
	}

	/** One tick to the wall at 12, and 5 until it starts. Then it is pulled to the eyes, and taken 1 block and half its width from the player. */
	private static List<Integer> expectedReturns() {
		List<Integer> all = new ArrayList<>();
		for (int level = 1; level <= 3; level++) {
			double eyes = SKY - 0.62 + 1.62;
			double y = SKY + 1.5;
			double z = 12.0 - 0.05F;
			double fall = 0.0;
			double speed = 0.0;
			int ticks = 6;
			while (z - 0.25 >= 0.5 + 0.3 + 1.0) {
				double up = eyes - y;
				double back = 0.5 - z;
				y += up * 0.015 * level;
				double length = Math.sqrt(up * up + back * back);
				fall = fall * 0.95 + up / length * 0.05 * level;
				speed = speed * 0.95 + back / length * 0.05 * level;
				y += fall;
				z += speed;
				fall *= 0.99F;
				speed *= 0.99F;
				ticks++;
			}
			all.add(ticks);
		}
		return all;
	}

	/** Only in a thunderstorm and under the sky. */
	private static void checkChanneling(final MinecraftServer server) {
		WorldServer world = world(server);
		EntityPlayerMP player = player(server);
		StringBuilder results = new StringBuilder();
		for (String place : new String[] {"clear", "storm", "roof", "plain"}) {
			weather(server, !place.equals("clear"));
			BlockPos roof = new BlockPos(0, (int) SKY + 4, 3);
			if (place.equals("roof")) {
				world.setBlockState(roof, Blocks.stone.getDefaultState());
			}
			int before = world.weatherEffects.size();
			EntityPig pig = put(new EntityPig(world), 0.5, SKY - 0.4, 3.0);
			fly(server, player, place.equals("plain") ? trident() : trident(ExtraEnchantment.CHANNELING, 1), SKY, 0.5, 8.0).onUpdate();
			List<Entity> bolts = world.weatherEffects.subList(before, world.weatherEffects.size());
			results.append(place).append(' ').append(bolts.stream().filter(bolt -> bolt instanceof EntityLightningBolt && bolt.posX == 0.5 && bolt.posZ == 3.5
					&& bolt.posY == (int) SKY - 1).count()).append(' ');
			bolts.forEach(Entity::setDead);
			world.weatherEffects.clear();
			pig.setDead();
			world.setBlockToAir(roof);
			flying(server).forEach(Entity::setDead);
		}
		weather(server, false);
		LOGGER.info("How many lightning bolts Channeling calls: {}", results);
		check(results.toString().equals("clear 0 storm 1 roof 0 plain 0 "), "it should not call " + results);
	}

	private static void weather(final MinecraftServer server, final boolean isStormy) {
		world(server).getWorldInfo().setCleanWeatherTime(isStormy ? 0 : 100000);
		world(server).getWorldInfo().setRainTime(100000);
		world(server).getWorldInfo().setThunderTime(100000);
		world(server).getWorldInfo().setRaining(isStormy);
		world(server).getWorldInfo().setThundering(isStormy);
		world(server).setRainStrength(isStormy ? 1.0F : 0.0F);
		world(server).setThunderStrength(isStormy ? 1.0F : 0.0F);
		server.getConfigurationManager().sendPacketToAllPlayers(new S2BPacketChangeGameState(RAIN_STRENGTH, isStormy ? 1.0F : 0.0F));
	}

	private static void checkSaved(final MinecraftServer server) {
		BlockPos wall = new BlockPos(0, (int) SKY, 5);
		world(server).setBlockState(wall, Blocks.stone.getDefaultState());
		EntityTrident trident = fly(server, player(server), trident(ExtraEnchantment.LOYALTY, 2), SKY + 0.5, 0.5, 8.0);
		trident.onUpdate();
		NBTTagCompound saved = new NBTTagCompound();
		check(trident.writeToNBTOptional(saved) && saved.getString("id").equals("version-extra.trident"), "a world should keep it: " + saved);
		trident.setDead();
		world(server).setBlockToAir(wall);
		check(saved.getCompoundTag("item").getString("id").equals("version-extra:trident") && !saved.getBoolean("DealtDamage") && saved.getBoolean("inGround")
				&& saved.getByte("pickup") == 1 && saved.getByte("shake") == 7 && saved.getString("Owner").equals(player(server).getUniqueID().toString()),
				"it should be kept as the newer game does: " + saved);
		EntityTrident read = new EntityTrident(world(server));
		read.readFromNBT(saved);
		NBTTagCompound again = new NBTTagCompound();
		read.writeToNBTOptional(again);
		check(again.equals(saved) && read.isGlinting(), "it should be read again, not as " + again);
	}

	private static void checkEnchantments(final MinecraftServer server) {
		TreeMap<String, Integer> found = new TreeMap<>();
		for (int round = 0; round < 6000; round++) {
			List<EnchantmentData> list = EnchantmentHelper.buildEnchantmentList(world(server).rand, trident(), 1 + round % 30);
			List<EnchantmentData> all = list == null ? new ArrayList<>() : list;
			all.forEach(data -> found.merge(name(data.enchantmentobj) + data.enchantmentLevel, 1, Integer::sum));
			check(all.stream().noneMatch(data -> data.enchantmentobj == ExtraEnchantment.RIPTIDE) || all.stream().noneMatch(data ->
					data.enchantmentobj == ExtraEnchantment.LOYALTY || data.enchantmentobj == ExtraEnchantment.CHANNELING), "no table should give Riptide with those");
		}
		LOGGER.info("What enchanting tables offer for tridents: {}", found);
		check(found.keySet().containsAll(Arrays.asList("loyalty1", "loyalty2", "loyalty3", "impaling1", "impaling2", "impaling3", "impaling4", "riptide1", "riptide2",
				"channeling1", "durability1")) && found.keySet().stream().allMatch(name -> name.matches("(loyalty|impaling|riptide|channeling|durability|mending"
				+ "|vanishing_curse)\\d")), "it should not offer " + found);
		StringBuilder numbers = new StringBuilder();
		ExtraEnchantment[] all = {ExtraEnchantment.LOYALTY, ExtraEnchantment.IMPALING, ExtraEnchantment.RIPTIDE, ExtraEnchantment.CHANNELING};
		for (ExtraEnchantment enchantment : all) {
			int most = enchantment.getMaxLevel();
			numbers.append(enchantment.getWeight()).append(' ').append(most).append(' ').append(enchantment.getMinEnchantability(1)).append(' ')
					.append(enchantment.getMinEnchantability(most)).append(' ').append(enchantment.getMaxEnchantability(1)).append(' ')
					.append(enchantment.getMaxEnchantability(most)).append("; ");
			check(!enchantment.canApply(new ItemStack(Items.diamond_sword)) && enchantment.canApply(trident()), "only tridents should take it");
		}
		check(numbers.toString().equals("5 3 12 26 50 50; 2 5 1 33 21 53; 2 3 17 31 50 50; 1 1 25 25 50 50; "), "the levels and costs should not be " + numbers);
		TreeSet<String> excluded = new TreeSet<>();
		for (ExtraEnchantment first : all) {
			for (ExtraEnchantment second : all) {
				if (first != second && !first.canApplyTogether(second)) {
					excluded.add(name(first) + "-" + name(second));
				}
			}
		}
		check(excluded.equals(new TreeSet<>(Arrays.asList("riptide-loyalty", "loyalty-riptide", "riptide-channeling", "channeling-riptide"))),
				"these should not exclude each other: " + excluded);
		check(!Enchantment.sharpness.canApply(trident()) && Enchantment.unbreaking.canApply(trident()), "a trident is no sword");
	}

	private static String name(final Enchantment enchantment) {
		return enchantment.getName().replaceAll(".*[.:]", "");
	}

	/** Holding the key for a moment throws it, and walking there brings it back. */
	private static void checkUse(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			world(server).setBlockState(new BlockPos(0, GROUND, 4), Blocks.stone.getDefaultState());
			world(server).setBlockState(new BlockPos(0, GROUND + 1, 4), Blocks.stone.getDefaultState());
		});
		give(context, trident(ExtraEnchantment.IMPALING, 1));
		context.runOnClient(client -> client.thePlayer.rotationPitch = 10.0F);
		TestWorld.waitForAnswer(context, 10);
		PlayedSounds.take(context);
		context.holdKey(settings -> settings.keyBindUseItem);
		context.waitTicks(5);
		context.releaseKey(settings -> settings.keyBindUseItem);
		TestWorld.waitForAnswer(context, 5);
		check(context.computeOnServer(server -> flying(server).isEmpty() && player(server).getHeldItem() != null), "a click should not throw it");
		context.holdKey(settings -> settings.keyBindUseItem);
		context.waitTicks(14);
		context.releaseKey(settings -> settings.keyBindUseItem);
		context.waitFor("the trident", client -> !tridents(client).isEmpty());
		TestWorld.waitForAnswer(context, 30);
		String heard = PlayedSounds.takeNames(context, "item.trident.");
		check(heard.equals("throw hit_ground"), "a throw should not sound like \"" + heard + "\"");
		double[] there = context.computeOnServer(server -> place(flying(server).get(0)));
		double[] seen = context.computeOnClient(client -> place(tridents(client).get(0)));
		LOGGER.info("The trident sticks at {}, and the client sees it at {}", Arrays.toString(there), Arrays.toString(seen));
		check(Math.abs(there[2] - (4.0 - 0.05F)) < 1.0E-6, "it should stick in the wall");
		for (int index = 0; index < there.length; index++) {
			check(Math.abs(there[index] - seen[index]) < 0.05, "the client should see it in the same place");
		}
		context.runOnClient(client -> {
			EntityTrident trident = tridents(client).get(0);
			check(trident.isGlinting() && trident.shootingEntity == client.thePlayer && trident.getName().equals("Trident"), "the client should know what it is");
			check(client.thePlayer.getHeldItem() == null, "it should have left the hand");
		});
		context.runOnServer(server -> player(server).playerNetServerHandler.setPlayerLocation(0.5, GROUND, 3.0, 0.0F, 10.0F));
		TestWorld.waitForAnswer(context, 5);
		check(context.computeOnServer(server -> flying(server).isEmpty() && player(server).getHeldItem() != null
				&& ExtraEnchantment.IMPALING.level(player(server).getHeldItem()) == 1 && player(server).getHeldItem().getItemDamage() == 1), "the player should take it");
		context.runOnServer(server -> player(server).playerNetServerHandler.setPlayerLocation(0.5, GROUND, 0.5, 0.0F, 0.0F));
	}

	private static double[] place(final Entity entity) {
		return new double[] {entity.posX, entity.posY, entity.posZ};
	}

	private static List<EntityTrident> tridents(final Minecraft client) {
		return client.theWorld.loadedEntityList.stream().filter(entity -> entity instanceof EntityTrident && entity.isEntityAlive())
				.map(entity -> (EntityTrident) entity).collect(Collectors.toList());
	}

	private static void give(final ClientGameTestContext context, final ItemStack stack) {
		context.runOnServer(server -> player(server).inventory.setInventorySlotContents(0, stack));
		TestWorld.waitForAnswer(context, 15);
	}

	/** The client sees it come back as the server does, although nobody tells it when that starts. */
	private static void checkReturnOnClient(final ClientGameTestContext context) {
		give(context, trident(ExtraEnchantment.LOYALTY, 1));
		PlayedSounds.take(context);
		context.holdKey(settings -> settings.keyBindUseItem);
		context.waitTicks(14);
		context.releaseKey(settings -> settings.keyBindUseItem);
		context.waitFor("the trident", client -> !tridents(client).isEmpty());
		context.waitFor("the trident on its way back", client -> tridents(client).stream().allMatch(trident -> trident.noClip && trident.motionZ < -0.05));
		context.waitFor("the trident in the hand", client -> client.thePlayer.getHeldItem() != null && tridents(client).isEmpty());
		String heard = PlayedSounds.takeNames(context, "item.trident.");
		check(heard.equals("throw hit_ground return"), "it should be heard to return, not \"" + heard + "\"");
		context.runOnServer(server -> {
			world(server).setBlockToAir(new BlockPos(0, GROUND, 4));
			world(server).setBlockToAir(new BlockPos(0, GROUND + 1, 4));
			player(server).inventory.clear();
		});
	}

	private static String motion(final Entity entity) {
		return String.format(Locale.ROOT, "%.3f %.3f %.3f", entity.motionX + 0.0, entity.motionY + 0.0, entity.motionZ + 0.0);
	}

	/** Lets go of a trident with Riptide, as the key does, on the client and the server. */
	private static void spin(final ClientGameTestContext context, final int level, final float yaw, final float pitch, final boolean isInRain) {
		context.runOnServer(server -> {
			weather(server, isInRain);
			player(server).playerNetServerHandler.setPlayerLocation(0.5, GROUND, 0.5, yaw, pitch);
			player(server).inventory.setInventorySlotContents(0, trident(ExtraEnchantment.RIPTIDE, level));
		});
		TestWorld.waitForAnswer(context, 10);
		context.holdKey(settings -> settings.keyBindUseItem);
		context.waitTicks(14);
		context.releaseKey(settings -> settings.keyBindUseItem);
	}

	private static void checkRiptide(final ClientGameTestContext context) {
		PlayedSounds.take(context);
		spin(context, 1, 0.0F, 0.0F, false);
		context.waitTicks(3);
		check(context.computeOnServer(server -> flying(server).isEmpty() && !SpinAttack.isActive(player(server)) && !player(server).isUsingItem()),
				"Riptide should do nothing in dry places");
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			player.onGround = false;
			// The rain can stop while the player holds it, and they can get onto something.
			ItemStack held = trident(ExtraEnchantment.RIPTIDE, 1);
			player.inventory.setInventorySlotContents(player.inventory.currentItem, held);
			held.getItem().onPlayerStoppedUsing(held, player.worldObj, player, ALL_TICKS - 10);
			check(!SpinAttack.isActive(player) && held.getItemDamage() == 0, "Riptide should need the rain until the end");
			weather(server, true);
			EntityPig pig = put(new EntityPig(world(server)), player.posX, player.posY, player.posZ);
			player.mountEntity(pig);
			held.getItem().onPlayerStoppedUsing(held, player.worldObj, player, ALL_TICKS - 10);
			check(!SpinAttack.isActive(player) && held.getItemDamage() == 0, "Riptide should not throw riders");
			player.mountEntity(null);
			pig.setDead();
			player.playerNetServerHandler.setPlayerLocation(0.5, GROUND, 0.5, 0.0F, 0.0F);
			player.onGround = false;
			StringBuilder speeds = new StringBuilder();
			for (int level = 1; level <= 3; level++) {
				player.motionX = 0.0;
				player.motionY = 0.0;
				player.motionZ = 0.0;
				player.rotationYaw = level == 3 ? 90.0F : 0.0F;
				player.rotationPitch = level == 2 ? -90.0F : level == 3 ? 30.0F : 0.0F;
				check(launch(player, trident(ExtraEnchantment.RIPTIDE, level), 10) == null, "with Riptide, it should not fly itself");
				speeds.append(motion(player)).append("; ");
				check(SpinAttack.isActive(player) && player.getHeldItem().getItemDamage() == 1, "the player should be thrown, and the trident wear off");
				((EntityAccessor) player).versionextra$setFlag(2, false);
			}
			LOGGER.info("How fast each level of Riptide throws a player ahead, up, and down to the west: {}", speeds);
			check(speeds.toString().replace("-0.000", "0.000").equals("0.000 0.000 1.500; 0.000 2.250 0.000; -2.598 -1.500 0.000; "), "it should not throw at " + speeds);
			player.motionX = 0.0;
			player.motionY = 0.0;
			player.motionZ = 0.0;
			player.rotationYaw = 0.0F;
			player.rotationPitch = 0.0F;
			player.inventory.clear();
		});
		TestWorld.waitForAnswer(context, 30);
		PlayedSounds.take(context);
		List<String> client = new ArrayList<>();
		spin(context, 1, 0.0F, -20.0F, true);
		for (int tick = 0; tick < 40; tick++) {
			client.add(context.computeOnClient(game -> String.format(Locale.ROOT, "%s %.2f %.2f %.1f %.2f", SpinAttack.isActive(game.thePlayer), game.thePlayer.posY - GROUND,
					game.thePlayer.posZ, game.thePlayer.height, game.thePlayer.getEyeHeight())));
			context.waitTicks(1);
		}
		LOGGER.info("What the client sees of its player, how high and far they are, and how high their box and eyes are: {}", client);
		// The server only tells of the start after a moment.
		int end = IntStream.range(0, client.size()).filter(tick -> client.get(tick).startsWith("true")).max().orElse(0);
		check(end >= 18 && end <= 23, "it should be over after 20 ticks, not " + end);
		check(client.stream().filter(line -> line.startsWith("true")).skip(1).allMatch(line -> line.endsWith(" 0.6 0.40")) && client.get(39).endsWith(" 1.8 1.62"),
				"the player should be low as long as it takes");
		double highest = client.stream().mapToDouble(line -> Double.parseDouble(line.split(" ")[1])).max().orElse(0.0);
		check(highest > 2.2 && highest < 3.2, "the player should be lifted by 1.2 and then thrown up, not up to " + highest);
		String heard = PlayedSounds.takeNames(context, "item.trident.");
		check(heard.equals("riptide_1"), "it should be heard, not \"" + heard + "\"");
		double[] apart = context.computeOnServer(server -> place(player(server)));
		double[] own = context.computeOnClient(game -> place(game.thePlayer));
		check(Math.abs(apart[2] - own[2]) < 0.1 && own[2] > 12.0, "the server should let the player fly: " + Arrays.toString(apart) + " " + Arrays.toString(own));
	}

	/** Whoever is in the way is hurt by 8 and what a fall adds, whatever the player holds, and throws them back. */
	private static void checkSpinHits(final ClientGameTestContext context) {
		int id = context.computeOnServer(server -> {
			player(server).playerNetServerHandler.setPlayerLocation(0.5, GROUND, 0.5, 0.0F, 0.0F);
			EntityCow cow = put(new EntityCow(world(server)), 0.5, GROUND, 4.5);
			cow.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.0);
			cow.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1.0);
			return cow.getEntityId();
		});
		spin(context, 1, 0.0F, 0.0F, true);
		context.waitTicks(1);
		context.waitFor("the end of the spin", client -> !SpinAttack.isActive(client.thePlayer) && client.thePlayer.posZ > 2.0);
		// The server may be ahead, and end the spin before the client has got to the cow.
		context.waitFor("the player to be thrown back", client -> client.thePlayer.motionZ < 0.0);
		double first = context.computeOnClient(client -> client.thePlayer.posZ);
		TestWorld.waitForAnswer(context, 2);
		String result = context.computeOnServer(server -> {
			EntityCow cow = (EntityCow) world(server).getEntityByID(id);
			String hurt = hurt(cow) + " " + player(server).getHeldItem().getItemDamage();
			cow.setDead();
			return hurt;
		});
		double z = context.computeOnClient(client -> client.thePlayer.posZ);
		LOGGER.info("The spin hurt a cow and wore the trident by {}, and the player is at {} and then at {}", result, first, z);
		check(result.equals("12.0 2"), "it should be a critical hit of 8, as the player falls, and wear the trident off twice, not " + result);
		check(z < first - 0.05, "the player should be thrown back, not go from " + first + " to " + z);
		TestWorld.waitForAnswer(context, 30);
	}

	private static void checkSpinEnds(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			for (int y = 0; y < 5; y++) {
				world(server).setBlockState(new BlockPos(0, GROUND + y, 4), Blocks.stone.getDefaultState());
			}
		});
		spin(context, 1, 0.0F, 0.0F, true);
		int ticks = 0;
		int seen = 0;
		while (ticks++ < 25) {
			seen += context.<Boolean>computeOnClient(client -> SpinAttack.isActive(client.thePlayer)) ? 1 : 0;
			context.waitTicks(1);
		}
		check(seen > 0 && seen < 8, "a wall should end it, not after " + seen + " ticks");
		context.runOnServer(server -> {
			for (int y = 0; y < 5; y++) {
				world(server).setBlockToAir(new BlockPos(0, GROUND + y, 4));
			}
			weather(server, false);
			player(server).inventory.clear();
			player(server).playerNetServerHandler.setPlayerLocation(0.5, GROUND, 0.5, 0.0F, 0.0F);
		});
		TestWorld.waitForAnswer(context, 10);
	}

	private static void checkLooks(final ClientGameTestContext context) {
		context.runOnServer(server -> player(server).setPositionAndRotation(0.5, GROUND, 0.5, 0.0F, 20.0F));
		context.runOnClient(VersionExtraTridentGameTest::checkShape);
		context.runOnClient(VersionExtraTridentGameTest::checkThrown);
		give(context, trident());
		context.runOnClient(client -> {
			HeldPlaces.expectFirstPerson(client, "a trident", inHand(own()));
			HeldPlaces.expectThirdPerson(client, client.thePlayer, "a trident", inHand(display(0.0F, 60.0F, 0.0F, 11.0F, 17.0F, -2.0F, 1.0F)));
			checkArms(client, -0.31415927F);
			for (int ticks : new int[] {1, 5, 10, 60}) {
				checkRaised(client, ticks);
			}
			client.thePlayer.setItemInUse(client.thePlayer.getHeldItem(), ALL_TICKS - 20);
			HeldPlaces.expectThirdPerson(client, client.thePlayer, "a raised trident", inHand(display(0.0F, 90.0F, 180.0F, 8.0F, -17.0F, 9.0F, 1.0F)));
			checkArms(client, (float) -Math.PI);
			client.thePlayer.clearItemInUse();
		});
		for (int view = 0; view < 3; view++) {
			int shown = view;
			context.runOnClient(client -> client.gameSettings.thirdPersonView = shown);
			context.waitTicks(3);
			context.takeScreenshot("version-extra-trident-" + view);
		}
		context.holdKey(settings -> settings.keyBindUseItem);
		context.waitTicks(15);
		context.takeScreenshot("version-extra-trident-raised-2");
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 0);
		context.waitTicks(2);
		context.takeScreenshot("version-extra-trident-raised-0");
		context.runOnServer(server -> player(server).inventory.setInventorySlotContents(0, null));
		context.releaseKey(settings -> settings.keyBindUseItem);
		context.runOnServer(server -> fly(server, null, trident(ExtraEnchantment.LOYALTY, 1), GROUND + 2.0, 3.0, 0.2));
		TestWorld.waitForAnswer(context, 40);
		context.takeScreenshot("version-extra-trident-in-ground");
		context.runOnServer(server -> flying(server).forEach(Entity::setDead));
	}

	/** The boxes of the newer game's model are upside down in the file, and a block higher. */
	private static void checkShape(final Minecraft client) {
		TreeSet<String> expected = new TreeSet<>();
		for (double[] box : new double[][] {{-0.5, 2.0, 1.0, 25.0}, {-1.5, 0.0, 3.0, 2.0}, {-2.5, -3.0, 1.0, 4.0}, {-0.5, -4.0, 1.0, 4.0}, {1.5, -3.0, 1.0, 4.0}}) {
			for (int corner = 0; corner < 8; corner++) {
				expected.add(corner(box[0] + ((corner & 1) == 0 ? 0.0 : box[2]), 16.0 - box[1] - ((corner & 2) == 0 ? 0.0 : box[3]), (corner & 4) == 0 ? -0.5 : 0.5));
			}
		}
		IBakedModel model = client.getRenderItem().getItemModelMesher().getModelManager().getModel(new ModelResourceLocation("version-extra:trident_in_hand",
				"inventory"));
		List<BakedQuad> quads = new ArrayList<>(model.getGeneralQuads());
		for (EnumFacing side : EnumFacing.values()) {
			quads.addAll(model.getFaceQuads(side));
		}
		TreeSet<String> found = new TreeSet<>();
		for (BakedQuad quad : quads) {
			int[] data = quad.getVertexData();
			for (int vertex = 0; vertex < 4; vertex++) {
				int start = vertex * data.length / 4;
				found.add(corner(Float.intBitsToFloat(data[start]) * 16.0, Float.intBitsToFloat(data[start + 1]) * 16.0, Float.intBitsToFloat(data[start + 2]) * 16.0));
			}
		}
		check(quads.size() == 30 && found.equals(expected), "the trident should have the corners " + expected + ", not " + found);
	}

	private static String corner(final double x, final double y, final double z) {
		return String.format(Locale.ROOT, "%.2f %.2f %.2f", x + 0.0, y + 0.0, z + 0.0).replace("-0.00", "0.00");
	}

	/** {@code ThrownTridentRenderer}: the prongs are ahead. */
	private static void checkThrown(final Minecraft client) {
		EntityTrident trident = new EntityTrident(client.theWorld);
		trident.prevRotationYaw = 20.0F;
		trident.rotationYaw = 40.0F;
		trident.prevRotationPitch = -10.0F;
		trident.rotationPitch = -20.0F;
		Matrix4f place = HeldPlaces.only(DrawnItems.of(() -> client.getRenderManager().doRenderEntity(trident, 1.0, 2.0, 3.0, 0.0F, 0.5F, false))).place;
		Matrix4f expected = ModelView.of(() -> {
			GlStateManager.translate(1.0F, 2.0F, 3.0F);
			GlStateManager.rotate(30.0F - 90.0F, 0.0F, 1.0F, 0.0F);
			GlStateManager.rotate(-15.0F + 90.0F, 0.0F, 0.0F, 1.0F);
		});
		for (double[] point : new double[][] {{0.0, -4.0, 0.0}, {0.0, 27.0, 0.0}, {2.5, -3.0, 0.5}}) {
			// The game draws an item around its middle.
			Vec3 drawn = ModelView.transform(place, point[0] * SCALE - 0.5, 1.0 - point[1] * SCALE - 0.5, -point[2] * SCALE - 0.5);
			Vec3 wanted = ModelView.transform(expected, point[0] * SCALE, point[1] * SCALE, point[2] * SCALE);
			check(drawn.distanceTo(wanted) < PRECISION, "the point " + Arrays.toString(point) + " should be at " + wanted + ", not " + drawn);
		}
	}

	private static Matrix4f own() {
		return display(0.0F, -90.0F, 25.0F, -3.0F, 17.0F, 1.0F, 1.0F);
	}

	/** Its file has the shape a block too high. */
	private static Matrix4f inHand(final Matrix4f place) {
		return ModelView.multiply(place, ModelView.of(() -> GlStateManager.translate(0.0F, -1.0F, 0.0F)));
	}

	/** {@code FirstPersonHandsAndItemsRenderer} after {@code ticks}. */
	private static void checkRaised(final Minecraft client, final int ticks) {
		AbstractClientPlayer player = client.thePlayer;
		player.clearItemInUse();
		player.setItemInUse(player.getHeldItem(), ALL_TICKS - ticks);
		float held = ticks + FrameTime.partialTicks() - 1.0F;
		float power = Math.min(held / 10.0F, 1.0F);
		HeldPlaces.expectFirstPerson(client, "a trident after " + ticks + " ticks", ModelView.multiply(ModelView.of(() -> {
			GlStateManager.translate(-0.5F, 0.7F, 0.1F);
			GlStateManager.rotate(-55.0F, 1.0F, 0.0F, 0.0F);
			GlStateManager.rotate(35.3F, 0.0F, 1.0F, 0.0F);
			GlStateManager.rotate(-9.785F, 0.0F, 0.0F, 1.0F);
			GlStateManager.translate(0.0F, power > 0.1F ? MathHelper.sin((held - 0.1F) * 1.3F) * (power - 0.1F) * 0.004F : 0.0F, power * 0.2F);
			GlStateManager.scale(1.0F, 1.0F, 1.0F + power * 0.2F);
			GlStateManager.rotate(45.0F, 0.0F, -1.0F, 0.0F);
		}), inHand(own())));
		player.clearItemInUse();
	}

	/** Only the right arm moves, up to {@code pitch}. */
	private static void checkArms(final Minecraft client, final float pitch) {
		ModelBiped model = new ModelBiped();
		model.heldItemRight = 1;
		model.setRotationAngles(0.0F, 0.0F, 0.0F, 20.0F, 10.0F, SCALE, client.thePlayer);
		float[] arms = {model.bipedRightArm.rotateAngleX, model.bipedRightArm.rotateAngleY, model.bipedLeftArm.rotateAngleX, model.bipedLeftArm.rotateAngleY};
		check(Math.abs(arms[0] - pitch) < PRECISION && Math.abs(arms[1]) + Math.abs(arms[2]) + Math.abs(arms[3]) < PRECISION,
				"the arms should be at " + pitch + ", not " + Arrays.toString(arms));
	}

	/** The body lies in the direction it flies, and turns, with a whirl around it. */
	private static void checkSpinLooks(final ClientGameTestContext context) {
		give(context, trident(ExtraEnchantment.RIPTIDE, 1));
		context.runOnClient(client -> {
			AbstractClientPlayer player = client.thePlayer;
			RenderPlayer renderer = HeldPlaces.renderer(client, player);
			List<SpinLayer> layers = layers(renderer);
			check(layers.size() == 1 && draw(layers.get(0), player).isEmpty(), "without a spin, there should be no whirl");
			((EntityAccessor) player).versionextra$setFlag(2, true);
			player.rotationPitch = 30.0F;
			player.prevRotationPitch = 10.0F;
			Method rotate = Internals.method(RenderPlayer.class, "rotateCorpse", AbstractClientPlayer.class, float.class, float.class, float.class);
			Matrix4f drawn = ModelView.of(() -> Internals.call(rotate, renderer, player, 7.5F, 40.0F, 0.5F));
			HeldPlaces.expect("the body", drawn, ModelView.of(() -> {
				GlStateManager.rotate(180.0F - 40.0F, 0.0F, 1.0F, 0.0F);
				GlStateManager.rotate(-90.0F - 20.0F, 1.0F, 0.0F, 0.0F);
				GlStateManager.rotate(7.5F * -75.0F, 0.0F, 1.0F, 0.0F);
			}));
			checkWhirl(draw(layers.get(0), player));
			HeldPlaces.expectFirstPerson(client, "a trident in a spin", ModelView.multiply(ModelView.of(() -> {
				GlStateManager.translate(-0.4F, 0.8F, 0.3F);
				GlStateManager.rotate(65.0F, 0.0F, 1.0F, 0.0F);
				GlStateManager.rotate(-85.0F, 0.0F, 0.0F, 1.0F);
			}), inHand(own())));
			player.rotationPitch = 0.0F;
			player.prevRotationPitch = 0.0F;
			client.gameSettings.thirdPersonView = 2;
		});
		context.waitTicks(2);
		context.takeScreenshot("version-extra-trident-spin");
		context.runOnClient(client -> {
			((EntityAccessor) client.thePlayer).versionextra$setFlag(2, false);
			client.gameSettings.thirdPersonView = 0;
		});
	}

	private static List<SpinLayer> layers(final RenderPlayer renderer) {
		List<?> all = (List<?>) Internals.get(renderer, RendererLivingEntity.class, "layerRenderers");
		return all.stream().filter(layer -> layer instanceof SpinLayer).map(layer -> (SpinLayer) layer).collect(Collectors.toList());
	}

	private static List<DrawnVertices.Vertex> draw(final SpinLayer layer, final AbstractClientPlayer player) {
		// The game puts the boxes into lists for the graphics card when it draws them for the first time.
		for (Object box : (Object[]) Internals.get(layer, SpinLayer.class, "boxes")) {
			Internals.set(box, ModelRenderer.class, "compiled", false);
		}
		return DrawnVertices.of(() -> layer.doRenderLayer(player, 0.0F, 0.0F, 1.0F, 10.0F, 0.0F, 0.0F, SCALE));
	}

	/** Two boxes of 16 by 32 pixels, one behind the other: {@code SpinAttackEffectModel} before it scales and turns them. */
	private static void checkWhirl(final List<DrawnVertices.Vertex> vertices) {
		TreeSet<String> corners = vertices.stream().map(vertex -> corner(vertex.x * 16.0, vertex.y * 16.0, vertex.z * 16.0)).collect(Collectors.toCollection(TreeSet::new));
		TreeSet<String> expected = new TreeSet<>();
		for (double bottom : new double[] {-16.0 - 3.2 + 9.6, -16.0 - 3.2 + 19.2}) {
			for (int corner = 0; corner < 8; corner++) {
				expected.add(corner((corner & 1) == 0 ? -8.0 : 8.0, bottom + ((corner & 2) == 0 ? 0.0 : 32.0), (corner & 4) == 0 ? -8.0 : 8.0));
			}
		}
		check(corners.equals(expected), "the whirl should have the corners " + expected + ", not " + corners);
	}
}
