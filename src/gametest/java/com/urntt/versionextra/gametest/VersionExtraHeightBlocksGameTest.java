package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.waitForAnswer;
import static com.urntt.versionextra.gametest.TestWorld.waitForServer;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.height.Heights;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.BlockLilyPad;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockSapling;
import net.minecraft.block.BlockSkull;
import net.minecraft.block.BlockVine;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import net.minecraft.world.SpawnerAnimals;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.feature.WorldGenTrees;
import net.minecraft.world.storage.MapData;

/** Checks that blocks, mobs, commands, and maps do the same below 0 and above 255 as in between. */
final class VersionExtraHeightBlocksGameTest implements ClientGameTest {
	private static final int BOTTOM = -64;
	private static final int TOP = 319;
	private static final int TRIES = 4000;
	private static final int DRYING_TICKS = 60;
	/** A place that nothing else is near, for things that take room. */
	private static final BlockPos SITE = new BlockPos(24, -50, 24);

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runCommand("gamerule randomTickSpeed 0");
		context.runOnServer(server -> {
			WorldServer world = world(server);
			checkFalling(world);
			checkPistons(world);
			checkPlants(world);
			checkVines(world);
			checkWither(world);
			checkBeacon(world);
			checkMobs(world);
			checkSpawnPlaces(world);
			checkCold(world);
		});
		checkPortal(context);
		checkTrees(context);
		checkTicks(context);
		checkBuilding(context);
		checkCommands(context);
		checkMap(context);
		checkRespawn(context);
		context.leaveWorld();
	}

	private static void fill(final World world, final BlockPos from, final BlockPos to, final IBlockState state) {
		for (BlockPos pos : BlockPos.getAllInBox(from, to)) {
			world.setBlockState(pos, state, 2);
		}
	}

	private static void floor(final World world, final BlockPos center, final int reach, final Block block) {
		fill(world, center.add(-reach, 0, -reach), center.add(reach, 0, reach), block.getDefaultState());
	}

	/** Removes everything around the site and floors with it. */
	private static void clear(final World world, final BlockPos center, final int reach, final int up) {
		fill(world, center.add(-reach, -1, -reach), center.add(reach, up, reach), Blocks.air.getDefaultState());
	}

	private static void checkFalling(final WorldServer world) {
		for (Block block : new Block[] {Blocks.sand, Blocks.dragon_egg}) {
			world.setBlockState(SITE.up(20), block.getDefaultState(), 2);
			// On the lowest height itself, it would vanish, as on the lowest one of 1.8.9.
			world.setBlockState(new BlockPos(SITE.getX(), BOTTOM + 1, SITE.getZ()), Blocks.stone.getDefaultState(), 2);
			BlockFalling.fallInstantly = true;
			block.updateTick(world, SITE.up(20), world.getBlockState(SITE.up(20)), world.rand);
			BlockFalling.fallInstantly = false;
			// Dragon eggs replace what they land on.
			BlockPos landed = new BlockPos(SITE.getX(), BOTTOM + (block == Blocks.sand ? 2 : 1), SITE.getZ());
			check(world.getBlockState(landed).getBlock() == block, block.getUnlocalizedName() + " should fall down to the lowest blocks");
			world.setBlockToAir(landed);
			world.setBlockToAir(new BlockPos(SITE.getX(), BOTTOM + 1, SITE.getZ()));
		}
		world.setBlockState(SITE, Blocks.sand.getDefaultState(), 2);
		Blocks.sand.updateTick(world, SITE, world.getBlockState(SITE), world.rand);
		AxisAlignedBB column = new AxisAlignedBB(SITE.getX() - 1, BOTTOM - 9, SITE.getZ() - 1, SITE.getX() + 1, TOP + 9, SITE.getZ() + 1);
		check(world.getEntitiesWithinAABB(EntityFallingBlock.class, column).size() == 1, "sand below 0 should fall");
		world.getEntitiesWithinAABB(EntityFallingBlock.class, column).forEach(Entity::setDead);
		world.setBlockToAir(SITE);
		// Long after it began to fall, it only breaks outside the world.
		StringBuilder left = new StringBuilder();
		for (int y : new int[] {BOTTOM - 2, BOTTOM + 5, -20, 290, TOP + 5}) {
			EntityFallingBlock falling = new EntityFallingBlock(world, SITE.getX() + 0.5, y + 0.5, SITE.getZ() + 0.5, Blocks.sand.getDefaultState());
			falling.fallTime = 150;
			falling.onUpdate();
			left.append(falling.isDead ? "gone " : "falls ");
		}
		world.getEntitiesWithinAABB(EntityItem.class, column.expand(2.0, 2.0, 2.0)).forEach(Entity::setDead);
		check(left.toString().equals("gone falls falls falls gone "), "falling blocks should only break outside the world, not " + left);
		EntityMinecartEmpty cart = new EntityMinecartEmpty(world, 0.5, BOTTOM - 63.0, 0.5);
		cart.onUpdate();
		check(!cart.isDead, "minecarts should not die right below the lowest blocks");
		cart.setPosition(0.5, BOTTOM - 65.0, 0.5);
		cart.onUpdate();
		check(cart.isDead, "but in the void");
	}

	private static void checkPistons(final WorldServer world) {
		StringBuilder pushes = new StringBuilder();
		Object[][] places = {{BOTTOM - 1, EnumFacing.UP}, {BOTTOM, EnumFacing.UP}, {BOTTOM, EnumFacing.DOWN}, {BOTTOM + 1, EnumFacing.DOWN}, {-1, EnumFacing.DOWN},
				{0, EnumFacing.DOWN}, {255, EnumFacing.UP}, {TOP - 1, EnumFacing.UP}, {TOP, EnumFacing.UP}, {TOP, EnumFacing.DOWN}, {TOP + 1, EnumFacing.DOWN}};
		for (Object[] place : places) {
			pushes.append(BlockPistonBase.canPush(Blocks.stone, world, new BlockPos(0, (int) place[0], 0), (EnumFacing) place[1], false) ? 1 : 0);
		}
		check(pushes.toString().equals("01011111010"), "pistons should push everywhere in the world, not " + pushes);
	}

	private static void checkPlants(final WorldServer world) {
		for (int y : new int[] {BOTTOM, -30, 290, TOP - 1}) {
			BlockPos ground = new BlockPos(SITE.getX(), y, SITE.getZ());
			world.setBlockState(ground, Blocks.mycelium.getDefaultState(), 2);
			check(Blocks.brown_mushroom.canBlockStay(world, ground.up(), Blocks.brown_mushroom.getDefaultState()), "mushrooms should stay at " + (y + 1));
			world.setBlockState(ground, Blocks.water.getDefaultState(), 2);
			check(((BlockLilyPad) Blocks.waterlily).canBlockStay(world, ground.up(), Blocks.waterlily.getDefaultState()), "lily pads should stay at " + (y + 1));
			world.setBlockToAir(ground);
		}
		check(!((BlockLilyPad) Blocks.waterlily).canBlockStay(world, new BlockPos(0, TOP + 1, 0), Blocks.waterlily.getDefaultState()), "but not outside");
	}

	private static void checkVines(final WorldServer world) {
		IBlockState vine = Blocks.vine.getDefaultState().withProperty(BlockVine.NORTH, true);
		for (int y : new int[] {BOTTOM + 3, 300}) {
			BlockPos pos = new BlockPos(SITE.getX(), y, SITE.getZ());
			fill(world, pos.add(0, -2, -1), pos.add(0, 2, -1), Blocks.stone.getDefaultState());
			boolean up = false;
			boolean down = false;
			for (int i = 0; i < TRIES && !(up && down); i++) {
				clear(world, pos, 0, 1);
				world.setBlockState(pos, vine, 2);
				Blocks.vine.updateTick(world, pos, vine, world.rand);
				up |= world.getBlockState(pos.up()).getBlock() == Blocks.vine;
				down |= world.getBlockState(pos.down()).getBlock() == Blocks.vine;
			}
			check(up && down, "vines should grow up and down from " + y + ", not " + up + ", " + down);
			clear(world, pos.down(), 2, 4);
		}
	}

	private static void checkWither(final WorldServer world) {
		// Two heights above the bottom, which the game leaves free.
		BlockPos foot = new BlockPos(SITE.getX(), BOTTOM, SITE.getZ());
		world.setBlockState(foot, Blocks.soul_sand.getDefaultState(), 2);
		fill(world, foot.add(-1, 1, 0), foot.add(1, 1, 0), Blocks.soul_sand.getDefaultState());
		IBlockState skull = Blocks.skull.getDefaultState().withProperty(BlockSkull.FACING, EnumFacing.UP);
		for (int x = -1; x <= 0; x++) {
			world.setBlockState(foot.add(x, 2, 0), skull, 2);
			((TileEntitySkull) world.getTileEntity(foot.add(x, 2, 0))).setType(1);
		}
		BlockPos last = foot.add(1, 2, 0);
		check(Blocks.skull.canDispenserPlace(world, last, new ItemStack(Items.skull, 1, 1)), "dispensers should finish withers below 0");
		world.setBlockState(last, skull, 2);
		TileEntitySkull head = (TileEntitySkull) world.getTileEntity(last);
		head.setType(1);
		Blocks.skull.checkWitherSpawn(world, last, head);
		List<EntityWither> withers = world.getEntitiesWithinAABB(EntityWither.class, new AxisAlignedBB(foot.add(-3, -1, -3), foot.add(3, 5, 3)));
		check(withers.size() == 1, "and players, too");
		withers.forEach(Entity::setDead);
		clear(world, foot.up(), 2, 4);
	}

	private static void checkBeacon(final WorldServer world) {
		StringBuilder levels = new StringBuilder();
		for (int y : new int[] {BOTTOM + 1, -30, 290}) {
			BlockPos pos = new BlockPos(SITE.getX(), y, SITE.getZ());
			for (BlockPos ground : BlockPos.getAllInBox(new BlockPos(pos.getX(), 0, pos.getZ()), new BlockPos(pos.getX(), 3, pos.getZ()))) {
				world.setBlockToAir(ground);
			}
			floor(world, pos.down(), 1, Blocks.iron_block);
			world.setBlockState(pos, Blocks.beacon.getDefaultState(), 2);
			TileEntityBeacon beacon = (TileEntityBeacon) world.getTileEntity(pos);
			beacon.updateBeacon();
			levels.append(beacon.getField(0));
			BlockPos cover = new BlockPos(pos.getX(), 310, pos.getZ());
			world.setBlockState(cover, Blocks.stone.getDefaultState(), 2);
			beacon.updateBeacon();
			levels.append((boolean) Internals.get(beacon, TileEntityBeacon.class, "isComplete") ? " open " : " covered ");
			world.setBlockToAir(cover);
			clear(world, pos, 1, 1);
		}
		check(levels.toString().equals("1 covered 1 covered 1 covered "), "beacons should work at all heights, not " + levels);
	}

	private static void checkMobs(final WorldServer world) {
		floor(world, SITE, 6, Blocks.stone);
		floor(world, SITE.down(3), 8, Blocks.stone);
		EntityEnderman enderman = new EntityEnderman(world);
		enderman.setPosition(SITE.getX() + 0.5, SITE.getY() + 1.0, SITE.getZ() + 0.5);
		boolean teleported = (boolean) Internals.call(Internals.method(EntityEnderman.class, "teleportTo", double.class, double.class, double.class), enderman,
				SITE.getX() + 3.5, SITE.getY() + 9.0, SITE.getZ() + 3.5);
		check(teleported && enderman.posY == SITE.getY() + 1.0, "endermen should teleport to the ground below 0, not to " + enderman.posY);
		EntityBat bat = new EntityBat(world);
		bat.setPosition(SITE.getX() + 0.5, SITE.getY() + 2.0, SITE.getZ() + 0.5);
		bat.setIsBatHanging(false);
		int kept = 0;
		for (int i = 0; i < 100; i++) {
			BlockPos goal = SITE.add(5, 10, 5);
			Internals.set(bat, EntityBat.class, "spawnPosition", goal);
			Internals.call(Internals.method(EntityBat.class, "updateAITasks"), bat);
			kept += Internals.get(bat, EntityBat.class, "spawnPosition") == goal ? 1 : 0;
			bat.setIsBatHanging(false);
		}
		check(kept > 50, "bats should fly to where they want below 0, but only did " + kept + " times");
		EntityZombie zombie = new EntityZombie(world);
		zombie.setPosition(SITE.getX() + 5.5, SITE.getY() + 1.0, SITE.getZ() + 0.5);
		zombie.onGround = true;
		PathEntity path = zombie.getNavigator().getPathToXYZ(SITE.getX() + 8.5, SITE.getY() - 2.0, SITE.getZ() + 0.5);
		check(path != null && path.getFinalPathPoint().yCoord == SITE.getY() - 2, "mobs should jump down below 0, not go "
				+ (path == null ? null : path.getFinalPathPoint()));
		clear(world, SITE, 6, 1);
		clear(world, SITE.down(3), 8, 1);
	}

	private static void checkSpawnPlaces(final WorldServer world) {
		int chunkX = SITE.getX() >> 4;
		int chunkZ = SITE.getZ() >> 4;
		int[] before = spawnHeights(world, chunkX, chunkZ);
		world.setBlockState(SITE, Blocks.stone.getDefaultState(), 2);
		int[] with = spawnHeights(world, chunkX, chunkZ);
		world.setBlockToAir(SITE);
		int[] after = spawnHeights(world, chunkX, chunkZ);
		LOGGER.info("Mobs try to spawn from {} to {}, with a block at {} from {} to {}", before[0], before[1], SITE.getY(), with[0], with[1]);
		check(before[0] == 0 && before[1] == 15 && Arrays.equals(before, after), "mobs should spawn where 1.8.9 lets them if nothing is below 0");
		check(with[0] == BOTTOM && with[1] == 15, "and also below 0 where something is");
	}

	private static int[] spawnHeights(final World world, final int x, final int z) {
		int[] range = {Integer.MAX_VALUE, Integer.MIN_VALUE};
		for (int i = 0; i < TRIES; i++) {
			int y = ((BlockPos) Internals.call(Internals.method(SpawnerAnimals.class, "getRandomChunkPosition", World.class, int.class, int.class), null, world, x, z))
					.getY();
			range[0] = Math.min(range[0], y);
			range[1] = Math.max(range[1], y);
		}
		return range;
	}

	private static void checkCold(final WorldServer world) {
		byte[] biomes = world.getChunkFromBlockCoords(SITE).getBiomeArray();
		byte[] before = biomes.clone();
		Arrays.fill(biomes, (byte) BiomeGenBase.icePlains.biomeID);
		StringBuilder freezes = new StringBuilder();
		for (int y : new int[] {BOTTOM - 1, BOTTOM + 1, -20, 280, TOP, TOP + 1}) {
			BlockPos pos = new BlockPos(SITE.getX(), y, SITE.getZ());
			world.setBlockState(pos, Blocks.water.getDefaultState(), 2);
			freezes.append(world.canBlockFreeze(pos, false) ? 1 : 0);
			world.setBlockState(pos.down(), Blocks.stone.getDefaultState(), 2);
			world.setBlockToAir(pos);
			freezes.append(world.canSnowAt(pos, true) ? "1 " : "0 ");
			world.setBlockToAir(pos.down());
		}
		System.arraycopy(before, 0, biomes, 0, before.length);
		check(freezes.toString().equals("00 11 11 11 11 00 "), "water should freeze and snow should lie at all heights, not " + freezes);
	}

	private static void checkPortal(final ClientGameTestContext context) {
		BlockPos corner = new BlockPos(SITE.getX(), BOTTOM, SITE.getZ());
		context.runCommand("gamerule doMobSpawning true");
		context.runOnServer(server -> {
			WorldServer world = world(server);
			fill(world, corner, corner.add(3, 4, 0), Blocks.obsidian.getDefaultState());
			fill(world, corner.add(1, 1, 0), corner.add(2, 3, 0), Blocks.air.getDefaultState());
			BlockPos inside = corner.add(1, 3, 0);
			check(Blocks.portal.func_176548_d(world, inside), "portals should light at the bottom");
			// The first random number says that a pigman comes.
			Blocks.portal.updateTick(world, inside, world.getBlockState(inside), new Random() {
				private static final long serialVersionUID = 1L;

				@Override
				public int nextInt(final int bound) {
					return 0;
				}
			});
			List<EntityPigZombie> pigmen = world.getEntitiesWithinAABB(EntityPigZombie.class, new AxisAlignedBB(corner.add(-3, 0, -3), corner.add(6, 6, 3)));
			check(pigmen.size() == 1 && Math.abs(pigmen.get(0).posY - (BOTTOM + 1.1)) < 0.2, "pigmen should come from them, not " + pigmen);
			pigmen.forEach(Entity::setDead);
			EntityArmorStand traveler = new EntityArmorStand(world, SITE.getX() + 20.5, 10.0, SITE.getZ() + 0.5);
			Internals.set(traveler, Entity.class, "lastPortalVec", new Vec3(0.5, 1.0, 0.0));
			Internals.set(traveler, Entity.class, "teleportDirection", EnumFacing.NORTH);
			world.getDefaultTeleporter().placeInExistingPortal(traveler, 0.0F);
			LOGGER.info("Who comes to the overworld arrives at {}, {}, {}", traveler.posX, traveler.posY, traveler.posZ);
			check(Math.abs(traveler.posY - (BOTTOM + 1.0)) < 1.0 && Math.abs(traveler.posX - corner.getX()) < 5.0, "portals at the bottom should be found");
			fill(world, corner, corner.add(3, 4, 0), Blocks.air.getDefaultState());
		});
		context.runCommand("gamerule doMobSpawning false");
	}

	/** Lets {@code plants} grow until they do, and tells how high above {@code pos} the plant reaches; 0 if it does not grow. */
	private static int grow(final World world, final BlockPos pos, final Block ground, final IBlockState plant, final int size) {
		for (int i = 0; i < 60; i++) {
			fill(world, pos.down(), pos.add(size - 1, -1, size - 1), ground.getDefaultState());
			fill(world, pos, pos.add(size - 1, 0, size - 1), plant);
			if (plant.getBlock() == Blocks.sapling) {
				((BlockSapling) Blocks.sapling).generateTree(world, pos, plant, world.rand);
			} else {
				((IGrowable) plant.getBlock()).grow(world, world.rand, pos, plant);
			}
			if (world.getBlockState(pos).getBlock() != plant.getBlock()) {
				int height = 0;
				while (world.getBlockState(pos.up(height)).getBlock() != Blocks.air) {
					height++;
				}
				return height;
			}
		}
		return 0;
	}

	/** What players plant grows at all heights. What the world is made with does not. */
	private static void checkTrees(final ClientGameTestContext context) {
		// Large trees need two blocks below them, as in 1.8.9.
		BlockPos low = new BlockPos(-24, BOTTOM + 2, -24);
		BlockPos high = new BlockPos(-24, 280, -24);
		for (BlockPos pos : new BlockPos[] {low, high}) {
			for (BlockPlanks.EnumType kind : BlockPlanks.EnumType.values()) {
				for (int size = kind == BlockPlanks.EnumType.DARK_OAK ? 2 : 1; size <= 2; size++) {
					int width = size;
					int height = context.computeOnServer(server -> {
						int grown = grow(world(server), pos, Blocks.dirt, Blocks.sapling.getDefaultState().withProperty(BlockSapling.TYPE, kind), width);
						clear(world(server), pos, 9, 39);
						return grown;
					});
					LOGGER.info("A {} tree {} wide at {} grew {} high", kind, size, pos.getY(), height);
					check(height > 0, "a " + kind + " sapling should grow at " + pos.getY());
				}
			}
			for (Block mushroom : new Block[] {Blocks.brown_mushroom, Blocks.red_mushroom}) {
				int height = context.computeOnServer(server -> {
					int grown = grow(world(server), pos, Blocks.mycelium, mushroom.getDefaultState(), 1);
					clear(world(server), pos, 9, 12);
					return grown;
				});
				check(height >= 4, mushroom.getUnlocalizedName() + " should grow at " + pos.getY());
			}
		}
		context.runOnServer(server -> {
			for (BlockPos pos : new BlockPos[] {low, high, new BlockPos(-24, 253, -24)}) {
				boolean made = false;
				for (int i = 0; i < 20; i++) {
					world(server).setBlockState(pos.down(), Blocks.dirt.getDefaultState(), 2);
					made |= new WorldGenTrees(false).generate(world(server), new Random(i), pos);
				}
				check(!made, "no tree of the world itself should be made at " + pos.getY());
				clear(world(server), pos, 3, 9);
			}
			// A tree stops at the top.
			BlockPos top = new BlockPos(-24, TOP - 3, -24);
			check(grow(world(server), top, Blocks.dirt, Blocks.sapling.getDefaultState().withProperty(BlockSapling.TYPE, BlockPlanks.EnumType.BIRCH), 1) == 0,
					"no tree should grow without room");
			clear(world(server), top, 3, 3);
			world(server).setBlockState(high.down(), Blocks.dirt.getDefaultState(), 2);
			check(!new WorldGenTrees(false).generate(world(server), new Random(0), high), "a sapling should not let the world make trees up there");
			clear(world(server), high, 3, 9);
		});
	}

	private static boolean isDry(final MinecraftServer server, final BlockPos field) {
		return world(server).getBlockState(field) == Blocks.dirt.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.DIRT);
	}

	/** Time passes everywhere: at random, as planned, and for entities. */
	private static void checkTicks(final ClientGameTestContext context) {
		BlockPos field = SITE.up(3);
		BlockPos high = new BlockPos(SITE.getX(), 300, SITE.getZ());
		BlockPos[] springs = {SITE.add(3, 20, 3), new BlockPos(SITE.getX() + 3, 310, SITE.getZ() + 3)};
		context.runOnServer(server -> {
			for (BlockPos pos : new BlockPos[] {field, high}) {
				world(server).setBlockState(pos, Blocks.farmland.getDefaultState().withProperty(BlockFarmland.MOISTURE, 0));
			}
			for (BlockPos spring : springs) {
				floor(world(server), spring.down(5), 9, Blocks.stone);
				world(server).setBlockState(spring, Blocks.flowing_water.getDefaultState());
			}
		});
		// That many take the server a while, so it only does it until the fields are dry.
		context.runCommand("gamerule randomTickSpeed 1000");
		for (int ticks = 0; ticks < DRYING_TICKS && !context.computeOnServer(server -> isDry(server, field) && isDry(server, high)); ticks++) {
			waitForServer(context, 1);
		}
		context.runCommand("gamerule randomTickSpeed 0");
		waitForServer(context, 60);
		context.runOnServer(server -> {
			for (BlockPos pos : new BlockPos[] {field, high}) {
				check(isDry(server, pos), "farmland should dry at " + pos.getY());
				world(server).setBlockToAir(pos);
			}
			for (BlockPos spring : springs) {
				check(world(server).getBlockState(spring.down(4)).getBlock().getMaterial().isLiquid(), "water should flow down from " + spring.getY());
				fill(world(server), spring.add(-9, -5, -9), spring.add(9, 0, 9), Blocks.air.getDefaultState());
			}
		});
	}

	private static void checkBuilding(final ClientGameTestContext context) {
		BlockPos tower = new BlockPos(2, TOP - 2, 2);
		context.runCommand("gamemode 1 @a");
		context.runOnServer(server -> {
			floor(world(server), tower, 2, Blocks.stone);
			check(Heights.buildLimit(world(server), 256) == TOP + 1 && Heights.buildLimit(world(server), 100) == 100
					&& Heights.buildLimit(server.worldServerForDimension(-1), 256) == 256, "servers that chose a lower limit should keep it");
		});
		context.runCommand("tp @a 0.5 " + (TOP - 1) + " 0.5 0 0");
		context.waitFor("the player at the top", client -> client.thePlayer.posY == TOP - 1 && client.thePlayer.onGround);
		waitForAnswer(context, 4);
		check(place(context, tower, EnumFacing.UP).equals("stone air"), "there should be room for a block below the highest one");
		check(place(context, tower.up(), EnumFacing.UP).equals("stone stone"), "and for the highest one");
		check(place(context, tower.up(2), EnumFacing.UP).equals("stone stone"), "but not above it");
		context.runOnServer(server -> {
			player(server).playerNetServerHandler.processPlayerDigging(
					new C07PacketPlayerDigging(C07PacketPlayerDigging.Action.START_DESTROY_BLOCK, tower.up(2), EnumFacing.UP));
			check(world(server).isAirBlock(tower.up(2)), "players should be able to mine the highest block");
		});
		BlockPos cellar = new BlockPos(2, BOTTOM, 2);
		context.runOnServer(server -> floor(world(server), cellar.up(), 2, Blocks.stone));
		context.runCommand("tp @a 0.5 " + (BOTTOM + 2) + " 0.5 0 0");
		context.waitFor("the player at the bottom", client -> client.thePlayer.posY == BOTTOM + 2 && client.thePlayer.onGround);
		waitForAnswer(context, 4);
		context.runOnServer(server -> {
			player(server).playerNetServerHandler.processPlayerBlockPlacement(
					new C08PacketPlayerBlockPlacement(cellar.up(), EnumFacing.DOWN.getIndex(), new ItemStack(Blocks.stone), 0.5F, 0.0F, 0.5F));
			check(world(server).getBlockState(cellar).getBlock() == Blocks.stone, "players should be able to build down to the bottom");
		});
		// Whoever comes into a world inside of blocks is moved above them.
		double[] moved = context.computeOnClient(client -> {
			double before = client.thePlayer.posY;
			client.thePlayer.setPosition(2.5, BOTTOM + 0.5, 2.5);
			Internals.call(Internals.method(Entity.class, "preparePlayerToSpawn"), client.thePlayer);
			double low = client.thePlayer.posY;
			client.thePlayer.setPosition(2.5, TOP - 2 + 0.5, 2.5);
			Internals.call(Internals.method(Entity.class, "preparePlayerToSpawn"), client.thePlayer);
			double high = client.thePlayer.posY;
			client.thePlayer.setPosition(0.5, before, 0.5);
			return new double[] {low, high};
		});
		check(moved[0] >= BOTTOM + 2 && moved[0] < BOTTOM + 4 && moved[1] >= TOP && moved[1] < TOP + 2,
				"players should come out of the blocks, not to " + moved[0] + " and " + moved[1]);
		context.runOnServer(server -> {
			clear(world(server), cellar.up(), 2, 2);
			clear(world(server), tower.up(), 2, 1);
		});
		context.runCommand("gamemode 0 @a");
		TestWorld.moveToOrigin(context);
	}

	private static String place(final ClientGameTestContext context, final BlockPos on, final EnumFacing side) {
		return context.computeOnServer(server -> {
			player(server).inventory.setInventorySlotContents(player(server).inventory.currentItem, new ItemStack(Blocks.stone));
			player(server).playerNetServerHandler.processPlayerBlockPlacement(
					new C08PacketPlayerBlockPlacement(on, side.getIndex(), new ItemStack(Blocks.stone), 0.5F, 1.0F, 0.5F));
			BlockPos base = new BlockPos(on.getX(), TOP - 1, on.getZ());
			return name(world(server), base) + " " + name(world(server), base.up());
		});
	}

	private static String name(final World world, final BlockPos pos) {
		return Block.blockRegistry.getNameForObject(world.getBlockState(pos).getBlock()).getResourcePath();
	}

	private static int run(final MinecraftServer server, final String command) {
		int successes = server.getCommandManager().executeCommand(server, command);
		LOGGER.info("/{}: {}", command, successes);
		return successes;
	}

	private static void checkCommands(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			StringBuilder answers = new StringBuilder();
			for (String command : new String[] {"setblock 30 -64 30 stone", "setblock 30 319 30 stone", "setblock 30 -65 30 stone", "setblock 30 321 30 stone",
					"fill 30 -64 30 32 -60 32 brick_block", "fill 30 316 30 32 319 32 brick_block", "fill 30 -65 30 32 -60 32 stone",
					"clone 30 -64 30 32 -60 32 34 -50 34", "clone 30 -64 30 32 -60 32 34 315 34", "clone 30 -64 30 32 -60 32 34 317 34",
					"testforblocks 30 -64 30 32 -60 32 34 315 34", "testforblock 34 -50 34 brick_block", "tp @p 30.5 -59 30.5"}) {
				answers.append(run(server, command) > 0 ? 1 : 0);
			}
			check(answers.toString().equals("1100110110111"), "commands should reach all heights and no others, not " + answers);
			check(player(server).posY == -59.0, "players should be teleported below 0");
			// The ground is open here, so that what is below or above it counts.
			BlockPos center = new BlockPos(40, 0, 40);
			clear(world(server), center.up(), 6, 3);
			for (int y : new int[] {-30, 300}) {
				floor(world(server), new BlockPos(center.getX(), y, center.getZ()), 6, Blocks.stone);
				EntityArmorStand stand = new EntityArmorStand(world(server), center.getX(), 200.0, center.getZ());
				stand.setCustomNameTag("Spread");
				world(server).spawnEntityInWorld(stand);
				check(run(server, "spreadplayers 40 40 0 3 false @e[name=Spread]") > 0, "/spreadplayers should find ground at " + y);
				check(stand.posY == y + 1.0, "and put everyone on it, not at " + stand.posY);
				stand.setDead();
			}
			for (int y : new int[] {-30, 300}) {
				clear(world(server), new BlockPos(center.getX(), y, center.getZ()), 6, 1);
			}
			run(server, "fill 30 -64 30 36 -46 36 air");
			run(server, "fill 30 315 30 36 319 36 air");
		});
		TestWorld.moveToOrigin(context);
	}

	private static void checkMap(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			WorldServer world = world(server);
			// Next to each other: an open column down to redstone, one down to water, and an empty one.
			BlockPos hole = new BlockPos(10, 0, 10);
			for (int z = -2; z <= 1; z++) {
				fill(world, hole.add(0, 0, z), hole.add(2, 3, z), Blocks.air.getDefaultState());
				world.setBlockState(hole.add(0, -30, z), Blocks.redstone_block.getDefaultState(), 2);
				world.setBlockState(hole.add(1, -30, z), Blocks.water.getDefaultState(), 2);
				world.setBlockState(hole.add(1, -31, z), Blocks.water.getDefaultState(), 2);
				world.setBlockState(hole.add(1, -32, z), Blocks.stone.getDefaultState(), 2);
			}
			MapData map = new MapData("map_test");
			map.calculateMapCenter(0.0, 0.0, 0);
			map.d = 0;
			for (int i = 0; i < 16; i++) {
				Items.filled_map.updateMapData(world, player(server), map);
			}
			StringBuilder colors = new StringBuilder();
			for (int x = 0; x <= 3; x++) {
				int color = map.colors[hole.getX() + x - map.xCenter + 64 + (hole.getZ() - map.zCenter + 64) * 128] & 255;
				colors.append(color / 4 == MapColor.tntColor.colorIndex ? "redstone " : color / 4 == MapColor.waterColor.colorIndex ? "water"
						: color / 4 == MapColor.airColor.colorIndex ? "air " : color / 4 == MapColor.grassColor.colorIndex ? "grass" : "color " + color / 4 + " ");
				if (x == 1) {
					colors.append(color % 4).append(' ');
				}
			}
			check(colors.toString().equals("redstone water2 air grass"), "maps should show what is below 0, not " + colors);
			for (int z = -2; z <= 1; z++) {
				fill(world, hole.add(0, -32, z), hole.add(2, -30, z), Blocks.air.getDefaultState());
				fill(world, hole.add(0, 0, z), hole.add(2, 3, z), Blocks.dirt.getDefaultState());
			}
		});
	}

	/** Adventure maps let players come back exactly at the spawn point. If that is built over, it is above. */
	private static void checkRespawn(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			fill(world(server), new BlockPos(-1, 4, -1), new BlockPos(1, 270, 1), Blocks.stone.getDefaultState());
			world(server).getWorldInfo().setGameType(WorldSettings.GameType.ADVENTURE);
			player(server).onKillCommand();
		});
		context.waitFor("the death of the player", client -> client.thePlayer.getHealth() <= 0.0F);
		context.runOnClient(client -> client.thePlayer.respawnPlayer());
		context.waitFor("the player to come back", client -> client.thePlayer != null && client.thePlayer.getHealth() > 0.0F);
		double height = context.computeOnServer(server -> player(server).posY);
		check(height >= 271.0 && height < 273.0, "the player should come back above the tower, not at " + height);
	}
}
