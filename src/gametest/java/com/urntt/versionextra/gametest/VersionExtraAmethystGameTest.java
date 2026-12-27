package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.amethyst.BlockAmethystCluster;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.item.ExtraItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.audio.ISound;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;

/** Checks amethyst: how it grows, what it drops, where it chimes, and that tinted glass keeps light out. */
final class VersionExtraAmethystGameTest implements ClientGameTest {
	private static final BlockPos PLACE = new BlockPos(4, 7, 4);
	private static final int DROPS = 1500;
	private static final int TICKS = 6000;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraAmethystGameTest::checkRecipes);
		context.runOnServer(VersionExtraAmethystGameTest::checkGrowth);
		context.runOnServer(VersionExtraAmethystGameTest::checkShapes);
		context.runOnServer(VersionExtraAmethystGameTest::checkSupport);
		context.runOnServer(VersionExtraAmethystGameTest::checkDrops);
		checkPiston(context);
		checkHits(context);
		checkSteps(context);
		checkSounds(context);
		checkGlass(context);
		context.leaveWorld();
	}

	private static Block[] stages() {
		return new Block[] {ExtraBlocks.SMALL_AMETHYST_BUD, ExtraBlocks.MEDIUM_AMETHYST_BUD, ExtraBlocks.LARGE_AMETHYST_BUD,
				ExtraBlocks.AMETHYST_CLUSTER};
	}

	private static void checkRecipes(final MinecraftServer server) {
		ItemStack shard = new ItemStack(ExtraItems.AMETHYST_SHARD);
		checkMade(craft(server, shard, shard, null, shard, shard), Item.getItemFromBlock(ExtraBlocks.AMETHYST_BLOCK), 1);
		checkMade(craft(server, null, shard, null, shard, new ItemStack(Blocks.glass), shard, null, shard),
				Item.getItemFromBlock(ExtraBlocks.TINTED_GLASS), 2);
	}

	/** Something grows in every fifth random tick on one of six sides, so each side takes 30 ticks for a stage on average. */
	private static void checkGrowth(final MinecraftServer server) {
		World world = world(server);
		Block budding = ExtraBlocks.BUDDING_AMETHYST;
		check(budding.getTickRandomly() && !ExtraBlocks.AMETHYST_BLOCK.getTickRandomly(), "only budding amethyst should tick");
		world.setBlockState(PLACE, budding.getDefaultState());
		world.setBlockState(PLACE.west(), Blocks.stone.getDefaultState());
		// A bud that sits on the stone below the budding amethyst does not belong to it.
		world.setBlockState(PLACE.down(2), Blocks.stone.getDefaultState());
		IBlockState other = ExtraBlocks.SMALL_AMETHYST_BUD.getDefaultState();
		world.setBlockState(PLACE.down(), other);
		Random random = new Random(5);
		int changes = 0;
		int ticks = 0;
		String stages = "";
		for (; ticks < TICKS && !stages.equals("other cluster cluster cluster stone cluster "); ticks++) {
			String before = stages;
			budding.updateTick(world, PLACE, world.getBlockState(PLACE), random);
			StringBuilder now = new StringBuilder();
			for (EnumFacing side : EnumFacing.values()) {
				IBlockState state = world.getBlockState(PLACE.offset(side));
				String name = state.getBlock().getUnlocalizedName().replaceAll(".*[._]", "");
				now.append(state == other && side == EnumFacing.DOWN ? "other" : name).append(' ');
				check(side == EnumFacing.DOWN || !(state.getBlock() instanceof BlockAmethystCluster)
						|| state.getValue(BlockAmethystCluster.FACING) == side, "buds should point away from the block");
			}
			stages = now.toString();
			changes += before.isEmpty() || before.equals(stages) ? 0 : 1;
		}
		LOGGER.info("After {} random ticks and {} changes there are: {}", ticks, changes, stages);
		check(ticks < TICKS, "amethyst clusters should have grown on every free side, but there are " + stages);
		// 16 stages at 30 ticks each on each of 4 sides at a time: the slowest side takes about 200 ticks.
		check(ticks > 100 && ticks < 500, "the growth should take about 200 ticks, not " + ticks);
		int buds = 0;
		for (int tick = 0; tick < 3000; tick++) {
			world.setBlockToAir(PLACE.up());
			budding.updateTick(world, PLACE, world.getBlockState(PLACE), random);
			buds += world.isAirBlock(PLACE.up()) ? 0 : 1;
		}
		LOGGER.info("In 3000 random ticks, {} buds grow on one side", buds);
		// Five standard deviations are 50.
		check(Math.abs(buds - 100) < 50, "there should be about 100, one in 30 ticks, not " + buds);
		clear(world);
	}

	private static void clear(final World world) {
		for (EnumFacing side : EnumFacing.values()) {
			world.setBlockToAir(PLACE.offset(side));
		}
		world.setBlockToAir(PLACE);
		world.setBlockToAir(PLACE.down(2));
		takeItems(world);
	}

	/** Takes what lies around the place, and returns how many of each item there were. */
	private static String takeItems(final World world) {
		List<EntityItem> items = world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(PLACE, PLACE.add(1, 1, 1)).expand(4.0, 4.0, 4.0),
				Entity::isEntityAlive);
		String found = items.stream().collect(Collectors.groupingBy(item -> item.getEntityItem().getUnlocalizedName().replaceAll(".*\\.", ""),
				TreeMap::new, Collectors.summingInt(item -> item.getEntityItem().stackSize))).toString();
		items.forEach(Entity::setDead);
		return found;
	}

	private static void checkShapes(final MinecraftServer server) {
		World world = world(server);
		StringBuilder sizes = new StringBuilder();
		for (Block block : stages()) {
			for (EnumFacing side : new EnumFacing[] {EnumFacing.UP, EnumFacing.NORTH}) {
				IBlockState state = block.getDefaultState().withProperty(BlockAmethystCluster.FACING, side);
				check(block.getStateFromMeta(block.getMetaFromState(state)) == state, "the direction should be saved");
				world.setBlockState(PLACE, state, 2);
				AxisAlignedBB box = block.getCollisionBoundingBox(world, PLACE, state).offset(-PLACE.getX(), -PLACE.getY(), -PLACE.getZ());
				block.setBlockBoundsBasedOnState(world, PLACE);
				check(block.getBlockBoundsMinY() == box.minY && block.getBlockBoundsMaxZ() == box.maxZ && block.getBlockBoundsMinX() == box.minX,
						"the outline should be the shape");
				sizes.append(Math.round(box.minX * 16)).append('-').append(Math.round(box.maxX * 16)).append(' ').append(Math.round(box.minY * 16))
						.append('-').append(Math.round(box.maxY * 16)).append(' ').append(Math.round(box.minZ * 16)).append('-')
						.append(Math.round(box.maxZ * 16)).append(", ");
			}
			sizes.append(block.getLightValue()).append("; ");
		}
		world.setBlockToAir(PLACE);
		LOGGER.info("The shapes of buds and clusters that point up and north, and their light: {}", sizes);
		check(sizes.toString().equals("4-12 0-3 4-12, 4-12 4-12 13-16, 1; 3-13 0-4 3-13, 3-13 3-13 12-16, 2; "
				+ "3-13 0-5 3-13, 3-13 3-13 11-16, 4; 3-13 0-7 3-13, 3-13 3-13 9-16, 5; "), "the shapes are " + sizes);
	}

	/** Buds stick to the block that was clicked, and drop off with it. */
	private static void checkSupport(final MinecraftServer server) {
		World world = world(server);
		EntityPlayerMP player = player(server);
		world.setBlockState(PLACE, Blocks.stone.getDefaultState());
		ItemStack stack = new ItemStack(ExtraBlocks.AMETHYST_CLUSTER, 4);
		player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
		check(stack.onItemUse(player, world, PLACE, EnumFacing.EAST, 1.0F, 0.5F, 0.5F)
				&& world.getBlockState(PLACE.east()).getValue(BlockAmethystCluster.FACING) == EnumFacing.EAST, "a cluster should stick to the side");
		world.setBlockState(PLACE.up(2), Blocks.glass.getDefaultState());
		check(!stack.onItemUse(player, world, PLACE.up(2), EnumFacing.DOWN, 0.5F, 0.0F, 0.5F), "a cluster should not stick to glass");
		player.inventory.clear();
		world.setBlockToAir(PLACE.up(2));
		world.setBlockToAir(PLACE);
		check(world.isAirBlock(PLACE.east()), "the cluster should fall off with the block");
		String dropped = takeItems(world);
		check(dropped.equals("{amethyst_shard=2}"), "a cluster that falls off should drop 2 shards, not " + dropped);
	}

	private static void checkDrops(final MinecraftServer server) {
		World world = world(server);
		StringBuilder drops = new StringBuilder();
		Item[] tools = {null, Items.diamond_shovel, Items.wooden_pickaxe, ExtraItems.COPPER_PICKAXE};
		for (Item tool : tools) {
			drops.append(mined(server, ExtraBlocks.AMETHYST_CLUSTER, tool == null ? null : new ItemStack(tool))).append(' ');
		}
		for (Block block : new Block[] {ExtraBlocks.LARGE_AMETHYST_BUD, ExtraBlocks.BUDDING_AMETHYST, ExtraBlocks.AMETHYST_BLOCK, ExtraBlocks.TINTED_GLASS}) {
			drops.append(mined(server, block, new ItemStack(Items.iron_pickaxe))).append(' ');
		}
		LOGGER.info("What amethyst drops: {}", drops);
		check(drops.toString().equals("{amethyst_shard=2} {amethyst_shard=2} {amethyst_shard=4} {amethyst_shard=4} {} {} {amethyst_block=1} "
				+ "{tinted_glass=1} "), "amethyst drops " + drops);
		ItemStack silky = new ItemStack(Items.iron_pickaxe);
		silky.addEnchantment(Enchantment.silkTouch, 1);
		drops.setLength(0);
		for (Block block : new Block[] {ExtraBlocks.AMETHYST_CLUSTER, ExtraBlocks.SMALL_AMETHYST_BUD, ExtraBlocks.BUDDING_AMETHYST}) {
			drops.append(mined(server, block, silky.copy())).append(' ');
		}
		check(drops.toString().equals("{amethyst_cluster=1} {small_amethyst_bud=1} {} "), "with Silk Touch, amethyst drops " + drops);
		int shards = 0;
		ItemStack lucky = new ItemStack(Items.iron_pickaxe);
		lucky.addEnchantment(Enchantment.fortune, 3);
		for (int time = 0; time < DROPS; time++) {
			String dropped = mined(server, ExtraBlocks.AMETHYST_CLUSTER, lucky.copy());
			shards += Integer.parseInt(dropped.replaceAll("\\D", ""));
		}
		double average = (double) shards / DROPS;
		LOGGER.info("With Fortune III, a cluster drops {} shards on average", average);
		check(Math.abs(average - 8.8) < 0.6, "Fortune III should give 2.2 times as many shards, 8.8, not " + average);
	}

	private static String mined(final MinecraftServer server, final Block block, final ItemStack tool) {
		EntityPlayerMP player = player(server);
		player.inventory.setInventorySlotContents(player.inventory.currentItem, tool);
		world(server).setBlockState(PLACE, block.getDefaultState(), 2);
		player.theItemInWorldManager.tryHarvestBlock(PLACE);
		check(world(server).isAirBlock(PLACE), "the block should be gone");
		player.inventory.clear();
		return takeItems(world(server));
	}

	/** Pistons break buds, clusters, and budding amethyst. */
	private static void checkPiston(final ClientGameTestContext context) {
		for (Block block : new Block[] {ExtraBlocks.AMETHYST_CLUSTER, ExtraBlocks.BUDDING_AMETHYST, ExtraBlocks.AMETHYST_BLOCK}) {
			context.runOnServer(server -> {
				World world = world(server);
				world.setBlockState(PLACE.down(), Blocks.stone.getDefaultState());
				world.setBlockState(PLACE, block.getDefaultState());
				world.setBlockState(PLACE.west(), Blocks.piston.getDefaultState().withProperty(BlockPistonBase.FACING, EnumFacing.EAST));
				world.setBlockState(PLACE.west(2), Blocks.redstone_block.getDefaultState());
			});
			TestWorld.waitForServer(context, 6);
			context.runOnServer(server -> {
				World world = world(server);
				boolean isMoved = world.getBlockState(PLACE.east()).getBlock() == block;
				String dropped = takeItems(world);
				check(isMoved == (block == ExtraBlocks.AMETHYST_BLOCK) && world.getBlockState(PLACE).getBlock() == Blocks.piston_head
						&& dropped.equals(block == ExtraBlocks.AMETHYST_CLUSTER ? "{amethyst_shard=2}" : "{}"),
						"a piston should break " + block.getUnlocalizedName() + ", but it moved: " + isMoved + ", and dropped " + dropped);
				world.setBlockToAir(PLACE.west(2));
				world.setBlockToAir(PLACE.west());
				clear(world);
				world.setBlockToAir(PLACE.east());
			});
		}
	}

	/** Everything that flies makes amethyst chime where it hits it, other blocks stay silent, and stuck arrows do as well. */
	private static void checkHits(final ClientGameTestContext context) {
		List<Double> pitches = new ArrayList<>();
		for (Block block : new Block[] {ExtraBlocks.AMETHYST_BLOCK, ExtraBlocks.BUDDING_AMETHYST, ExtraBlocks.AMETHYST_CLUSTER, Blocks.stone}) {
			context.runOnServer(server -> {
				world(server).setBlockState(PLACE.down(), Blocks.stone.getDefaultState());
				world(server).setBlockState(PLACE, block.getDefaultState());
			});
			TestWorld.waitForAnswer(context, 2);
			for (String kind : new String[] {"arrow", "snowball", "fireball", "bobber"}) {
				PlayedSounds.take(context);
				context.runOnServer(server -> shoot(server, kind));
				TestWorld.waitForAnswer(context, 12);
				List<ISound> sounds = PlayedSounds.take(context);
				String chimes = sounds.stream().map(sound -> sound.getSoundLocation().getResourcePath().replaceFirst("^block\\.", "")).collect(Collectors.joining(" "));
				sounds.forEach(sound -> pitches.add((double) sound.getPitch()));
				LOGGER.info("A flying {} that hits {}: \"{}\"", kind, block.getUnlocalizedName(), chimes);
				check(chimes.equals(block == Blocks.stone ? "" : "amethyst_block.chime"), "a flying " + kind + " should "
						+ (block == Blocks.stone ? "not " : "") + "make " + block.getUnlocalizedName() + " chime once, but one heard \"" + chimes + "\"");
				context.runOnServer(server -> {
					for (Entity entity : world(server).loadedEntityList) {
						if (!(entity instanceof EntityPlayerMP)) {
							entity.setDead();
						}
					}
					world(server).setBlockToAir(PLACE.up());
				});
			}
		}
		LOGGER.info("The pitches of these chimes: {}", pitches);
		// The game tells of pitches in steps of 1/63.
		check(pitches.stream().distinct().count() > 6 && pitches.stream().allMatch(pitch -> pitch > 0.48 && pitch < 1.72),
				"the pitches should be random, from 0.5 to 1.7, not " + pitches);
		context.runOnServer(server -> clear(world(server)));
	}

	private static void shoot(final MinecraftServer server, final String kind) {
		World world = world(server);
		EntityPlayerMP player = player(server);
		Entity flying;
		switch (kind) {
			case "arrow":
				flying = new EntityArrow(world);
				break;
			case "snowball":
				flying = new EntitySnowball(world);
				break;
			case "fireball":
				flying = new EntitySmallFireball(world, 0.0, 0.0, 0.0, 0.0, -1.0, 0.0);
				break;
			default:
				player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(Items.fishing_rod));
				flying = new EntityFishHook(world, player);
				break;
		}
		flying.setPosition(PLACE.getX() + 0.5, PLACE.getY() + 2.5, PLACE.getZ() + 0.5);
		flying.motionX = 0.0;
		flying.motionY = -0.5;
		flying.motionZ = 0.0;
		world.spawnEntityInWorld(flying);
	}

	/** A chime every 20 ticks at the most under a player who walks, louder each time; none on stone or while standing. */
	private static void checkSteps(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			for (int z = -1; z < 24; z++) {
				world(server).setBlockState(new BlockPos(0, 3, z), ExtraBlocks.AMETHYST_BLOCK.getDefaultState());
			}
		});
		context.runCommand("tp @a 0.5 4 0.5 0 0");
		TestWorld.waitForAnswer(context, 25);
		check(PlayedSounds.takeNames(context, "").isEmpty(), "standing on amethyst should be silent");
		context.holdKey(settings -> settings.keyBindForward);
		context.waitTicks(65);
		context.releaseKey(settings -> settings.keyBindForward);
		List<ISound> played = PlayedSounds.take(context);
		List<ISound> chimes = played.stream().filter(sound -> sound.getSoundLocation().getResourcePath().equals("block.amethyst_block.chime"))
				.collect(Collectors.toList());
		long steps = played.stream().filter(sound -> sound.getSoundLocation().getResourcePath().equals("block.amethyst_block.step")).count();
		LOGGER.info("Walking on amethyst for 65 ticks: {} steps, and chimes as loud as {}", steps,
				chimes.stream().map(ISound::getVolume).collect(Collectors.toList()));
		check(chimes.size() == 3 && steps > 4, "there should be 3 chimes and more steps, but there were " + chimes.size() + " and " + steps);
		// 26.4.1's own steps: 0.1 + 1.2 * 0.07 first, then the last one faded for about 23 ticks and 0.07 more.
		double[] loudness = {0.184, 0.262, 0.335};
		double played1 = chimes.get(0).getVolume() / loudness[0];
		for (int chime = 0; chime < loudness.length; chime++) {
			check(Math.abs(chimes.get(chime).getVolume() / played1 - loudness[chime]) < 0.01, "chime " + chime + " should be as loud as "
					+ loudness[chime] + ", not " + chimes.get(chime).getVolume() / played1);
		}
		context.runCommand("tp @a 0.5 4 0.5 0 0");
	}

	/** Buds have their own sounds when they are placed and break, and clusters step for all of them. */
	private static void checkSounds(final ClientGameTestContext context) {
		StringBuilder names = new StringBuilder();
		for (Block block : stages()) {
			names.append(block.stepSound.getPlaceSound()).append(' ').append(block.stepSound.getBreakSound()).append(' ')
					.append(block.stepSound.getStepSound()).append(' ');
		}
		check(names.toString().replace("version-extra:block.", "").equals("small_amethyst_bud.place small_amethyst_bud.break amethyst_cluster.step "
				+ "medium_amethyst_bud.place medium_amethyst_bud.break amethyst_cluster.step large_amethyst_bud.place large_amethyst_bud.break "
				+ "amethyst_cluster.step amethyst_cluster.place amethyst_cluster.break amethyst_cluster.step "), "the sounds are " + names);
		PlayedSounds.take(context);
		context.runOnServer(server -> {
			ItemStack stack = new ItemStack(ExtraBlocks.AMETHYST_BLOCK);
			player(server).inventory.setInventorySlotContents(0, stack);
			stack.onItemUse(player(server), world(server), PLACE.down(4), EnumFacing.UP, 0.5F, 1.0F, 0.5F);
			player(server).inventory.clear();
		});
		TestWorld.waitForAnswer(context, 3);
		String heard = PlayedSounds.takeNames(context, "");
		check(heard.equals("block.amethyst_block.place"), "placing amethyst should sound so, but one heard \"" + heard + "\"");
		context.runOnServer(server -> world(server).setBlockToAir(PLACE.down(3)));
	}

	/** Neither the sky nor glowstone shines through tinted glass, and torches stand on it as on glass. */
	private static void checkGlass(final ClientGameTestContext context) {
		StringBuilder light = new StringBuilder();
		for (Block block : new Block[] {Blocks.glass, ExtraBlocks.TINTED_GLASS}) {
			context.runOnServer(server -> {
				World world = world(server);
				for (int x = -1; x <= 1; x++) {
					for (int y = -1; y <= 1; y++) {
						for (int z = -1; z <= 1; z++) {
							world.setBlockState(PLACE.add(x, y, z), (x == 0 && y == 0 && z == 0 ? Blocks.air : block).getDefaultState());
						}
					}
				}
				world.setBlockState(PLACE.east(2), Blocks.glowstone.getDefaultState());
			});
			TestWorld.waitForAnswer(context, 5);
			light.append(context.<String>computeOnServer(server -> world(server).getLightFor(EnumSkyBlock.SKY, PLACE) + " "
					+ world(server).getLightFor(EnumSkyBlock.BLOCK, PLACE) + " "));
			light.append(context.<String>computeOnClient(client -> client.theWorld.getLightFor(EnumSkyBlock.SKY, PLACE) + " "
					+ client.theWorld.getLightFor(EnumSkyBlock.BLOCK, PLACE) + "; "));
		}
		LOGGER.info("The light of the sky and of glowstone inside glass and inside tinted glass: {}", light);
		check(light.toString().equals("15 13 15 13; 0 0 0 0; "), "tinted glass should keep all light out, but inside there is " + light);
		context.runOnServer(server -> {
			World world = world(server);
			Block glass = ExtraBlocks.TINTED_GLASS;
			check(Blocks.torch.canPlaceBlockAt(world, PLACE.up(2)), "a torch should stand on tinted glass");
			check(!World.doesBlockHaveSolidTopSurface(world, PLACE.up()) && !glass.isNormalCube(world, PLACE.up()), "nothing should spawn on it");
			check(glass.getBlockHardness(world, PLACE) == 0.3F && glass.getMapColor(glass.getDefaultState())
					== MapColor.grayColor, "it should break like glass and be gray on maps");
			for (int x = -1; x <= 2; x++) {
				for (int y = -1; y <= 1; y++) {
					for (int z = -1; z <= 1; z++) {
						world.setBlockToAir(PLACE.add(x, y, z));
					}
				}
			}
		});
	}
}
