package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.TestWorld.GROUND;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.arrow.EntitySpectralArrow;
import com.urntt.versionextra.item.ExtraItems;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.block.BlockDispenser;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings.GameType;

/** Checks spectral arrows: how players and dispensers shoot them, what they do, and how they look. */
final class VersionExtraSpectralArrowGameTest implements ClientGameTest {
	private static final BlockPos DISPENSER = new BlockPos(5, GROUND + 1, 5);
	private static final double HEALTH = 1000.0;
	private static final int DRAWN = 20;
	private static final int FLIGHT = 10;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(server -> {
			ItemStack dust = new ItemStack(Items.glowstone_dust);
			checkMade(craft(server, null, dust, null, dust, new ItemStack(Items.arrow), dust, null, dust), ExtraItems.SPECTRAL_ARROW, 2);
		});
		checkOrder(context);
		context.runOnServer(VersionExtraSpectralArrowGameTest::checkPower);
		checkHit(context);
		checkFlight(context);
		checkPickup(context);
		context.runOnServer(VersionExtraSpectralArrowGameTest::checkDispenser);
		context.runOnServer(VersionExtraSpectralArrowGameTest::checkSaved);
		context.leaveWorld();
	}

	/** The first arrows of the inventory are shot, whichever kind they are. Infinity only spares plain ones. */
	private static void checkOrder(final ClientGameTestContext context) {
		String shot = context.computeOnServer(server -> {
			StringBuilder shots = new StringBuilder();
			shots.append(shoot(server, false, GameType.SURVIVAL, ExtraItems.SPECTRAL_ARROW, null)).append("; ");
			shots.append(shoot(server, false, GameType.SURVIVAL, ExtraItems.SPECTRAL_ARROW, Items.arrow)).append("; ");
			shots.append(shoot(server, false, GameType.SURVIVAL, Items.arrow, ExtraItems.SPECTRAL_ARROW)).append("; ");
			shots.append(shoot(server, true, GameType.SURVIVAL, ExtraItems.SPECTRAL_ARROW, null)).append("; ");
			shots.append(shoot(server, true, GameType.SURVIVAL, Items.arrow, null)).append("; ");
			shots.append(shoot(server, false, GameType.CREATIVE, ExtraItems.SPECTRAL_ARROW, null)).append("; ");
			shots.append(shoot(server, false, GameType.CREATIVE, null, null)).append("; ");
			shots.append(shoot(server, false, GameType.SURVIVAL, null, null));
			return shots.toString();
		});
		LOGGER.info("What bows shoot, who may pick it up, and what is left: {}", shot);
		check(shot.equals("spectral 1, 1 -; spectral 1, 1 2; plain 1, 1 2; spectral 1, 1 -; plain 2, 2 -; spectral 2, 2 -; plain 2, - -; no, - -"),
				"bows shot " + shot);
	}

	/** Draws a bow and looses it with two of each item in the inventory. */
	private static String shoot(final MinecraftServer server, final boolean isInfinite, final GameType mode, final Item first, final Item second) {
		EntityPlayerMP player = player(server);
		player.theItemInWorldManager.setGameType(mode);
		ItemStack bow = new ItemStack(Items.bow);
		if (isInfinite) {
			bow.addEnchantment(Enchantment.infinity, 1);
		}
		player.inventory.clear();
		player.inventory.setInventorySlotContents(player.inventory.currentItem, bow);
		player.inventory.setInventorySlotContents(5, first == null ? null : new ItemStack(first, 2));
		player.inventory.setInventorySlotContents(9, second == null ? null : new ItemStack(second, 2));
		EntityArrow arrow = draw(player, bow, DRAWN);
		String shot = (arrow == null ? "no" : (arrow instanceof EntitySpectralArrow ? "spectral " : "plain ") + arrow.canBePickedUp) + ", "
				+ left(player, 5) + " " + left(player, 9);
		player.inventory.clear();
		player.theItemInWorldManager.setGameType(GameType.SURVIVAL);
		return shot;
	}

	private static String left(final EntityPlayerMP player, final int slot) {
		ItemStack stack = player.inventory.getStackInSlot(slot);
		return stack == null ? "-" : String.valueOf(stack.stackSize);
	}

	/** Uses {@code bow} for {@code ticks}, and takes what it shoots out of the world again. */
	private static EntityArrow draw(final EntityPlayerMP player, final ItemStack bow, final int ticks) {
		bow.useItemRightClick(player.worldObj, player);
		if (!player.isUsingItem()) {
			return null;
		}
		bow.getItem().onPlayerStoppedUsing(bow, player.worldObj, player, bow.getMaxItemUseDuration() - ticks);
		player.clearItemInUse();
		List<EntityArrow> arrows = player.worldObj.loadedEntityList.stream().filter(entity -> entity instanceof EntityArrow && entity.isEntityAlive())
				.map(entity -> (EntityArrow) entity).collect(Collectors.toList());
		arrows.forEach(EntityArrow::setDead);
		check(arrows.size() <= 1, "a bow should shoot one arrow, not " + arrows.size());
		return arrows.isEmpty() ? null : arrows.get(0);
	}

	/** A bow shoots them as far and as hard as plain ones, with all of its enchantments, and wears out as much. */
	private static void checkPower(final MinecraftServer server) {
		for (int ticks : new int[] {2, 3, 10, DRAWN}) {
			String spectral = shot(server, ExtraItems.SPECTRAL_ARROW, ticks);
			String plain = shot(server, Items.arrow, ticks);
			LOGGER.info("After {} ticks, a bow shoots a spectral arrow like this: {}", ticks, spectral);
			check(spectral.equals(plain), "after " + ticks + " ticks, a bow should shoot spectral arrows as it does others: " + plain + ", not "
					+ spectral);
			check(spectral.equals("no, 0") == (ticks == 2), "a bow should need three ticks");
		}
	}

	private static String shot(final MinecraftServer server, final Item ammunition, final int ticks) {
		EntityPlayerMP player = player(server);
		ItemStack bow = new ItemStack(Items.bow);
		bow.addEnchantment(Enchantment.power, 5);
		bow.addEnchantment(Enchantment.punch, 2);
		bow.addEnchantment(Enchantment.flame, 1);
		player.inventory.setInventorySlotContents(player.inventory.currentItem, bow);
		player.inventory.setInventorySlotContents(5, new ItemStack(ammunition));
		EntityArrow arrow = draw(player, bow, ticks);
		player.inventory.clear();
		String shot = "no";
		if (arrow != null) {
			NBTTagCompound saved = new NBTTagCompound();
			arrow.writeToNBT(saved);
			// It scatters a little, which these steps are too large to show.
			long speed = Math.round(Math.sqrt(arrow.motionX * arrow.motionX + arrow.motionY * arrow.motionY + arrow.motionZ * arrow.motionZ) * 4.0);
			shot = "speed " + speed + ", damage " + arrow.getDamage() + ", punch " + Internals.get(arrow, EntityArrow.class, "knockbackStrength")
					+ ", fire " + saved.getShort("Fire") + ", critical " + arrow.getIsCritical() + ", of the player " + (arrow.shootingEntity == player);
		}
		return shot + ", " + bow.getItemDamage();
	}

	/** It hurts as much as a plain arrow. 1.8.9 alone knows no glowing, which must not break anything. */
	private static void checkHit(final ClientGameTestContext context) {
		float[] hurt = context.computeOnServer(server -> {
			WorldServer world = world(server);
			return new float[] {hit(world, new EntitySpectralArrow(world, 0.5, GROUND + 1.0, 2.0)), hit(world, new EntityArrow(world, 0.5, GROUND + 1.0, 2.0))};
		});
		LOGGER.info("A spectral arrow takes {}, and a plain one {}", hurt[0], hurt[1]);
		check(hurt[0] == hurt[1] && hurt[0] > 0.0F, "a spectral arrow should hurt as much as others, not " + hurt[0] + " instead of " + hurt[1]);
	}

	private static float hit(final WorldServer world, final EntityArrow arrow) {
		EntityPig pig = new EntityPig(world);
		pig.setPosition(0.5, GROUND + 0.5, 3.5);
		pig.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(HEALTH);
		pig.setHealth((float) HEALTH);
		world.spawnEntityInWorld(pig);
		arrow.motionZ = 2.0;
		for (int tick = 0; tick < FLIGHT && arrow.isEntityAlive(); tick++) {
			arrow.onUpdate();
		}
		pig.setDead();
		check(!arrow.isEntityAlive(), "the arrow should hit the pig");
		return (float) HEALTH - pig.getHealth();
	}

	/** The client sees which arrow it is, and the swirls that it leaves. */
	private static void checkFlight(final ClientGameTestContext context) {
		int id = context.computeOnServer(server -> {
			WorldServer world = world(server);
			EntityArrow arrow = new EntitySpectralArrow(world, 0.5, GROUND + 3.0, 3.5);
			arrow.motionZ = 0.1;
			arrow.motionY = 0.3;
			world.spawnEntityInWorld(arrow);
			return arrow.getEntityId();
		});
		context.waitFor("the arrow", client -> client.theWorld.getEntityByID(id) != null);
		context.runOnClient(client -> {
			EntityArrow arrow = (EntityArrow) client.theWorld.getEntityByID(id);
			check(arrow instanceof EntitySpectralArrow, "the client should know it as a spectral arrow, not " + arrow);
			check(arrow.getName().equals("Spectral Arrow"), "it should be named, not " + arrow.getName());
			List<String> textures = DrawnTextures.of(() -> client.getRenderManager().renderEntityWithPosYaw(arrow, 0.0, 0.0, 0.0, 0.0F, 1.0F));
			check(textures.contains("textures/entity/projectiles/arrow_spectral.png"), "it should have its own texture, not " + textures);
			int before = swirls(client.effectRenderer.getStatistics());
			arrow.onUpdate();
			// The game adds particles at once, up to where there are too many.
			check(swirls(client.effectRenderer.getStatistics()) == before + 1, "it should leave a swirl in the air");
		});
		context.takeScreenshot("version-extra-spectral-arrow");
		context.waitFor("the arrow in the ground", client -> {
			EntityArrow arrow = (EntityArrow) client.theWorld.getEntityByID(id);
			return arrow != null && (boolean) Internals.get(arrow, EntityArrow.class, "inGround");
		});
		context.runOnClient(client -> {
			int before = swirls(client.effectRenderer.getStatistics());
			client.theWorld.getEntityByID(id).onUpdate();
			check(swirls(client.effectRenderer.getStatistics()) == before, "it should leave none once it is stuck");
		});
		context.runOnServer(server -> world(server).getEntityByID(id).setDead());
	}

	private static int swirls(final String statistics) {
		return Integer.parseInt(statistics.trim());
	}

	private static void checkPickup(final ClientGameTestContext context) {
		String found = context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			player.inventory.clear();
			for (EntityArrow arrow : new EntityArrow[] {new EntitySpectralArrow(world(server)), new EntityArrow(world(server))}) {
				arrow.setPosition(player.posX, player.posY, player.posZ);
				arrow.canBePickedUp = 1;
				Internals.set(arrow, EntityArrow.class, "inGround", true);
				arrow.onCollideWithPlayer(player);
				check(!arrow.isEntityAlive(), "the player should pick the arrow up");
			}
			String items = player.inventory.getStackInSlot(0) + " " + player.inventory.getStackInSlot(1) + " " + player.inventory.getStackInSlot(2);
			player.inventory.clear();
			return items;
		});
		check(found.equals("1xitem.version-extra.spectral_arrow@0 1xitem.arrow@0 null"), "the player should pick up one of each, not " + found);
	}

	private static void checkDispenser(final MinecraftServer server) {
		WorldServer world = world(server);
		world.setBlockState(DISPENSER, Blocks.dispenser.getDefaultState().withProperty(BlockDispenser.FACING, EnumFacing.WEST));
		TileEntityDispenser dispenser = (TileEntityDispenser) world.getTileEntity(DISPENSER);
		dispenser.setInventorySlotContents(4, new ItemStack(ExtraItems.SPECTRAL_ARROW, 2));
		Blocks.dispenser.updateTick(world, DISPENSER, world.getBlockState(DISPENSER), world.rand);
		List<EntitySpectralArrow> arrows = world.getEntities(EntitySpectralArrow.class, EntitySpectralArrow::isEntityAlive);
		check(arrows.size() == 1 && arrows.get(0).motionX < 0.0 && arrows.get(0).canBePickedUp == 1, "a dispenser should shoot one that can be picked up,"
				+ " not " + arrows);
		check(dispenser.getStackInSlot(4).stackSize == 1, "one should be left");
		arrows.forEach(EntitySpectralArrow::setDead);
		dispenser.clear();
		world.setBlockToAir(DISPENSER);
	}

	/** A world keeps for how long an arrow would make someone glow, under the newer game's name. */
	private static void checkSaved(final MinecraftServer server) {
		NBTTagCompound saved = new NBTTagCompound();
		new EntitySpectralArrow(world(server)).writeToNBT(saved);
		check(saved.getInteger("Duration") == 200, "an arrow should make someone glow for 200 ticks, not " + saved.getInteger("Duration"));
		saved.setInteger("Duration", 77);
		EntitySpectralArrow arrow = new EntitySpectralArrow(world(server));
		arrow.readFromNBT(saved);
		NBTTagCompound again = new NBTTagCompound();
		arrow.writeToNBT(again);
		check(again.getInteger("Duration") == 77, "an arrow should keep the time, not " + again.getInteger("Duration"));
		saved.removeTag("Duration");
		arrow = new EntitySpectralArrow(world(server));
		arrow.readFromNBT(saved);
		arrow.writeToNBT(again);
		check(again.getInteger("Duration") == 200, "without one, it should be 200, not " + again.getInteger("Duration"));
	}
}
