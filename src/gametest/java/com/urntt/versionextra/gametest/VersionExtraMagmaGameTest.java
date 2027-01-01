package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.block.ExtraBlocks;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Random;
import java.util.function.Function;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.particle.EntityRainFX;
import net.minecraft.client.particle.EntitySmokeFX;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.ForgeEventFactory;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** Checks magma blocks: what they are made of and take to break, whom they hurt, what burns and appears on them, and how they look. */
final class VersionExtraMagmaGameTest implements ClientGameTest {
	private static final BlockPos PLACE = new BlockPos(3, 3, 3);
	/** For two hits, and not for a third. */
	private static final int STANDING_TICKS = 16;
	private static final int FIRE_UPDATES = 400;
	private static final int RAIN_TICKS = 10;
	private static final int FULL_BRIGHTNESS = 0xF000F0;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraMagmaGameTest::checkBlock);
		checkMobs(context);
		checkPlayer(context);
		context.runOnServer(VersionExtraMagmaGameTest::checkFire);
		context.runOnServer(VersionExtraMagmaGameTest::checkSpawns);
		checkRain(context);
		checkLook(context);
		context.leaveWorld();
	}

	private static void checkBlock(final MinecraftServer server) {
		ItemStack cream = new ItemStack(Items.magma_cream);
		checkMade(craft(server, cream, cream, null, cream, cream), Item.getItemFromBlock(ExtraBlocks.MAGMA_BLOCK), 1);
		World world = world(server);
		EntityPlayerMP player = player(server);
		world.setBlockState(PLACE, ExtraBlocks.MAGMA_BLOCK.getDefaultState());
		String numbers = ExtraBlocks.MAGMA_BLOCK.getBlockHardness(world, PLACE) + " " + ExtraBlocks.MAGMA_BLOCK.getExplosionResistance(null) + " "
				+ ExtraBlocks.MAGMA_BLOCK.getLightValue(world, PLACE);
		player.inventory.clear();
		boolean byHand = ExtraBlocks.MAGMA_BLOCK.canHarvestBlock(world, PLACE, player);
		player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(Items.wooden_pickaxe));
		boolean byPickaxe = ExtraBlocks.MAGMA_BLOCK.canHarvestBlock(world, PLACE, player);
		player.inventory.clear();
		List<ItemStack> drops = ExtraBlocks.MAGMA_BLOCK.getDrops(world, PLACE, world.getBlockState(PLACE), 3);
		LOGGER.info("Magma: hardness, resistance, and light {}, dug by hand {}, with a pickaxe {}, drops {}", numbers, byHand, byPickaxe, drops);
		check(numbers.equals("0.5 0.5 3"), "magma should have a hardness of 0.5, a resistance of 0.5, and a light of 3, not " + numbers);
		check(!byHand && byPickaxe, "magma should need a pickaxe");
		check(drops.size() == 1, "magma should drop itself, not " + drops);
		checkMade(drops.get(0), Item.getItemFromBlock(ExtraBlocks.MAGMA_BLOCK), 1);
	}

	/** The health that {@code mob} loses in some ticks on {@code ground}. */
	private static float hurt(final ClientGameTestContext context, final Block ground, final Function<World, EntityLiving> mob) {
		int id = context.computeOnServer(server -> {
			WorldServer world = world(server);
			BlockPos.getAllInBox(PLACE.add(-1, 0, -1), PLACE.add(1, 0, 1)).forEach(pos -> world.setBlockState(pos, ground.getDefaultState()));
			EntityLiving entity = mob.apply(world);
			entity.tasks.taskEntries.clear();
			entity.targetTasks.taskEntries.clear();
			entity.enablePersistence();
			entity.setPosition(PLACE.getX() + 0.5, PLACE.getY() + 1.0, PLACE.getZ() + 0.5);
			world.spawnEntityInWorld(entity);
			return entity.getEntityId();
		});
		TestWorld.waitForServer(context, STANDING_TICKS);
		return context.computeOnServer(server -> {
			EntityLiving entity = (EntityLiving) world(server).getEntityByID(id);
			float lost = entity.getMaxHealth() - entity.getHealth();
			check(!entity.isBurning(), "magma should not set " + entity + " on fire");
			entity.setDead();
			return lost;
		});
	}

	private static EntityLiving resistant(final World world) {
		EntityPig pig = new EntityPig(world);
		pig.addPotionEffect(new PotionEffect(Potion.fireResistance.id, 1000));
		return pig;
	}

	private static void checkMobs(final ClientGameTestContext context) {
		float onStone = hurt(context, Blocks.stone, EntityPig::new);
		float onMagma = hurt(context, ExtraBlocks.MAGMA_BLOCK, EntityPig::new);
		float resistant = hurt(context, ExtraBlocks.MAGMA_BLOCK, VersionExtraMagmaGameTest::resistant);
		float immune = hurt(context, ExtraBlocks.MAGMA_BLOCK, EntityMagmaCube::new);
		LOGGER.info("The health that a pig loses on stone: {}, on magma: {}, with fire resistance: {}, and a magma cube: {}", onStone, onMagma, resistant,
				immune);
		check(onStone == 0.0F && onMagma == 2.0F && resistant == 0.0F && immune == 0.0F, "magma should only hurt who can burn, by 1 every 10 ticks");
		int id = context.computeOnServer(server -> {
			EntityItem item = new EntityItem(world(server), PLACE.getX() + 0.5, PLACE.getY() + 1.0, PLACE.getZ() + 0.5, new ItemStack(Items.stick));
			world(server).spawnEntityInWorld(item);
			return item.getEntityId();
		});
		TestWorld.waitForServer(context, STANDING_TICKS);
		context.runOnServer(server -> {
			check(world(server).getEntityByID(id) != null, "items should lie on magma");
			world(server).getEntityByID(id).setDead();
		});
	}

	/** The health that the player loses while they stand on the magma. */
	private static float stand(final ClientGameTestContext context, final boolean isSneaking) {
		if (isSneaking) {
			context.holdKey(settings -> settings.keyBindSneak);
			TestWorld.waitForServer(context, 3);
		}
		context.runCommand("tp @a 3.5 4 3.5 0 0");
		TestWorld.waitForAnswer(context, 5);
		context.runOnServer(server -> {
			player(server).setHealth(player(server).getMaxHealth());
			player(server).hurtResistantTime = 0;
		});
		TestWorld.waitForServer(context, STANDING_TICKS);
		float lost = context.computeOnServer(server -> player(server).getMaxHealth() - player(server).getHealth());
		context.releaseKey(settings -> settings.keyBindSneak);
		context.runCommand("tp @a 0.5 4 0.5 0 0");
		TestWorld.waitForAnswer(context, 3);
		return lost;
	}

	private static void checkPlayer(final ClientGameTestContext context) {
		context.runCommand("gamemode 0 @a");
		TestWorld.waitForAnswer(context, 2);
		float upright = stand(context, false);
		float sneaking = stand(context, true);
		String message = context.computeOnServer(server -> {
			player(server).hurtResistantTime = 0;
			ExtraBlocks.MAGMA_BLOCK.onEntityCollidedWithBlock(world(server), PLACE, player(server));
			// It is there until the player dies.
			String death = player(server).getCombatTracker().getDeathMessage().getUnformattedText();
			player(server).setHealth(player(server).getMaxHealth());
			return death;
		});
		context.runCommand("gamemode 1 @a");
		LOGGER.info("The health that a player loses on magma: {}, and while they sneak: {}. Who dies: {}", upright, sneaking, message);
		check(upright >= 1.0F && upright <= 2.0F && sneaking == 0.0F, "magma should hurt a player who stands on it upright, and not one who sneaks");
		check(message.endsWith(" discovered the floor was lava"), "the death should be told as in the newer game, not as: " + message);
	}

	/** Fire on magma never goes out. */
	private static void checkFire(final MinecraftServer server) {
		WorldServer world = world(server);
		BlockPos fire = PLACE.up();
		StringBuilder burning = new StringBuilder();
		for (Block ground : new Block[] {ExtraBlocks.MAGMA_BLOCK, Blocks.netherrack, Blocks.stone}) {
			world.setBlockState(PLACE, ground.getDefaultState());
			world.setBlockState(fire, Blocks.fire.getDefaultState());
			Random random = new Random(1);
			for (int update = 0; update < FIRE_UPDATES && world.getBlockState(fire).getBlock() == Blocks.fire; update++) {
				world.getBlockState(fire).getBlock().updateTick(world, fire, world.getBlockState(fire), random);
			}
			burning.append(world.getBlockState(fire).getBlock() instanceof BlockFire).append(' ');
			world.setBlockToAir(fire);
		}
		check(burning.toString().equals("true true false "), "fire should stay on magma and netherrack, and not on stone: " + burning);
		world.setBlockState(PLACE, ExtraBlocks.MAGMA_BLOCK.getDefaultState());
	}

	private static String spawns(final World world, final EntityLiving mob, final BlockPos ground) {
		mob.setPosition(ground.getX() + 0.5, ground.getY() + 1.0, ground.getZ() + 0.5);
		return ForgeEventFactory.canEntitySpawn(mob, world, ground.getX() + 0.5F, ground.getY() + 1.0F, ground.getZ() + 0.5F).name();
	}

	private static void checkSpawns(final MinecraftServer server) {
		World world = world(server);
		BlockPos stone = PLACE.east(3);
		world.setBlockState(stone, Blocks.stone.getDefaultState());
		String spawns = spawns(world, new EntityZombie(world), PLACE) + " " + spawns(world, new EntityZombie(world), stone) + " "
				+ spawns(world, new EntityMagmaCube(world), PLACE);
		check(spawns.equals("DENY DEFAULT DEFAULT"), "only mobs that do not burn should appear on magma, but a zombie, one on stone, and a magma cube have "
				+ spawns);
	}

	@SuppressWarnings("unchecked")
	private static int count(final Minecraft client, final Class<? extends EntityFX> kind) {
		int count = 0;
		for (List<EntityFX>[] layer : (List<EntityFX>[][]) Internals.get(client.effectRenderer, EffectRenderer.class, "fxLayers")) {
			for (List<EntityFX> particles : layer) {
				count += (int) particles.stream().filter(kind::isInstance).count();
			}
		}
		return count;
	}

	/** Rain on magma makes smoke, and drops on everything else. */
	private static void checkRain(final ClientGameTestContext context) {
		StringBuilder seen = new StringBuilder();
		for (Block ground : new Block[] {Blocks.stone, ExtraBlocks.MAGMA_BLOCK}) {
			context.runCommand("fill -12 3 -12 12 3 12 " + Block.blockRegistry.getNameForObject(ground));
			TestWorld.waitForAnswer(context, 5);
			seen.append(context.<String>computeOnClient(client -> {
				client.theWorld.setRainStrength(1.0F);
				client.effectRenderer.clearEffects(client.theWorld);
				for (int tick = 0; tick < RAIN_TICKS; tick++) {
					Internals.call(Internals.method(EntityRenderer.class, "addRainParticles"), client.entityRenderer);
				}
				client.theWorld.setRainStrength(0.0F);
				String found = (count(client, EntityRainFX.class) > 0 ? "drops" : "no drops") + (count(client, EntitySmokeFX.class) > 0 ? " and smoke, " : ", ");
				client.effectRenderer.clearEffects(client.theWorld);
				return found;
			}));
		}
		check(seen.toString().equals("drops, no drops and smoke, "), "rain should smoke on magma alone, but on stone and magma there were " + seen);
	}

	/** It glows in the dark, where stone is black. */
	private static void checkLook(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			int light = ExtraBlocks.MAGMA_BLOCK.getMixedBrightnessForBlock(client.theWorld, PLACE);
			check(light == FULL_BRIGHTNESS, "magma should be drawn as bright as in the sun, not " + Integer.toHexString(light));
		});
		context.runCommand("time set 18000");
		context.runCommand("fill -12 3 -12 12 3 0 stone");
		context.runCommand("tp @a 0.5 4 -2.5 0 40");
		TestWorld.waitForAnswer(context, 40);
		context.takeScreenshot("version-extra-magma");
		int[] colors = context.computeOnClient(client -> brightness(client));
		LOGGER.info("At night, magma has a brightness of {}, and stone one of {}", colors[0], colors[1]);
		check(colors[0] > 50 && colors[1] < 40, "magma should glow at night, and stone not, but they have brightnesses of " + colors[0] + " and " + colors[1]);
	}

	/** The brightness of the picture in its upper part, which shows magma, and above the hotbar, where there is stone. */
	private static int[] brightness(final Minecraft client) {
		int width = client.displayWidth;
		int height = client.displayHeight;
		ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);
		client.entityRenderer.updateCameraAndRender(1.0F, System.nanoTime());
		GL11.glReadPixels(0, 0, width, height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
		int[] sums = new int[2];
		int[] rows = {MathHelper.floor_double(height * 0.8), MathHelper.floor_double(height * 0.18)};
		for (int place = 0; place < 2; place++) {
			for (int x = width / 4; x < width / 4 + 100; x++) {
				sums[place] += pixels.get((rows[place] * width + x) * 4) & 0xFF;
			}
			sums[place] /= 100;
		}
		return sums;
	}
}
