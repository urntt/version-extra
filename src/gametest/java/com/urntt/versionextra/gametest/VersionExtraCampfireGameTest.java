package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.campfire.BlockCampfire;
import com.urntt.versionextra.campfire.TileEntityCampfire;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.TreeMap;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldSettings;

/** Checks campfires: how they are lit and put out, what they cook, whom they hurt, and how they look. */
final class VersionExtraCampfireGameTest implements ClientGameTest {
	private static final BlockPos PLACE = new BlockPos(3, 4, 3);
	private static final int SMOKE_LAYER = 1;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraCampfireGameTest::checkBlock);
		context.runOnServer(VersionExtraCampfireGameTest::checkLighting);
		context.runOnServer(VersionExtraCampfireGameTest::checkDispenser);
		checkArrow(context);
		context.runOnServer(VersionExtraCampfireGameTest::checkCooking);
		context.runOnServer(VersionExtraCampfireGameTest::checkDrops);
		checkDamage(context);
		checkFood(context);
		checkSmoke(context);
		context.runOnClient(VersionExtraCampfireGameTest::checkAnimations);
		context.leaveWorld();
	}

	private static IBlockState campfire(final boolean isLit) {
		return ExtraBlocks.CAMPFIRE.getDefaultState().withProperty(BlockCampfire.LIT, isLit);
	}

	private static TileEntityCampfire tile(final World world) {
		return (TileEntityCampfire) world.getTileEntity(PLACE);
	}

	private static void checkBlock(final MinecraftServer server) {
		ItemStack stick = new ItemStack(Items.stick);
		ItemStack log = new ItemStack(Blocks.log2, 1, 1);
		for (int coal = 0; coal < 2; coal++) {
			checkMade(craft(server, null, stick, null, stick, new ItemStack(Items.coal, 1, coal), stick, log, log, log),
					Item.getItemFromBlock(ExtraBlocks.CAMPFIRE), 1);
		}
		World world = world(server);
		EntityPlayerMP player = player(server);
		StringBuilder placed = new StringBuilder();
		for (int yaw = 0; yaw < 360; yaw += 90) {
			player.rotationYaw = yaw;
			placed.append(place(player, world)).append(' ');
		}
		world.setBlockState(PLACE, Blocks.water.getDefaultState());
		placed.append(place(player, world)).append(' ');
		world.setBlockState(PLACE, Blocks.flowing_water.getStateFromMeta(3));
		placed.append(place(player, world));
		player.rotationYaw = 0.0F;
		LOGGER.info("Campfires that are placed to four sides, in water, and in flowing water: {}", placed);
		check(placed.toString().equals("south+ west+ north+ east+ east- east+"), "a campfire should face where the player looks and be lit outside of "
				+ "water, not " + placed);
		for (EnumFacing facing : EnumFacing.HORIZONTALS) {
			for (boolean isLit : new boolean[] {false, true}) {
				IBlockState state = campfire(isLit).withProperty(BlockCampfire.FACING, facing);
				check(ExtraBlocks.CAMPFIRE.getStateFromMeta(ExtraBlocks.CAMPFIRE.getMetaFromState(state)) == state, state + " should be saved");
				world.setBlockState(PLACE, state);
				check(ExtraBlocks.CAMPFIRE.getLightValue(world, PLACE) == (isLit ? 15 : 0), "only a burning one should give light");
			}
		}
		check(ExtraBlocks.CAMPFIRE.getCollisionBoundingBox(world, PLACE, campfire(true)).maxY == PLACE.getY() + 0.4375
				&& ExtraBlocks.CAMPFIRE.getBlockHardness(world, PLACE) == 2.0F && ExtraBlocks.CAMPFIRE.getMaterial().isToolNotRequired(),
				"it should be 7 pixels high and break like wood");
		world.setBlockToAir(PLACE);
	}

	private static String place(final EntityPlayerMP player, final World world) {
		ItemStack stack = new ItemStack(ExtraBlocks.CAMPFIRE);
		player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
		check(stack.onItemUse(player, world, PLACE.down(), EnumFacing.UP, 0.5F, 1.0F, 0.5F), "the campfire should be placed");
		IBlockState state = world.getBlockState(PLACE);
		player.inventory.clear();
		world.setBlockToAir(PLACE);
		return state.getValue(BlockCampfire.FACING) + (state.getValue(BlockCampfire.LIT) ? "+" : "-");
	}

	/** Uses {@code stack} on the campfire in survival. Returns what the player holds then. */
	private static String use(final EntityPlayerMP player, final ItemStack stack) {
		player.theItemInWorldManager.setGameType(WorldSettings.GameType.SURVIVAL);
		player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
		World world = player.worldObj;
		player.theItemInWorldManager.activateBlockOrUseItem(player, world, stack, PLACE, EnumFacing.UP, 0.5F, 0.4F, 0.5F);
		player.theItemInWorldManager.setGameType(WorldSettings.GameType.CREATIVE);
		ItemStack held = player.getHeldItem();
		// The game takes the empty stack away after a click.
		String left = held == null || held.stackSize == 0 ? "nothing" : held.stackSize + "x" + held.getUnlocalizedName().substring("item.".length()) + "@" + held.getItemDamage();
		player.inventory.clear();
		return left + (world.getBlockState(PLACE).getValue(BlockCampfire.LIT) ? "+" : "-");
	}

	/** Flint and steel and fire charges light one, shovels and water put it out, and others do nothing. */
	private static void checkLighting(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		StringBuilder used = new StringBuilder();
		for (boolean isLit : new boolean[] {false, true}) {
			for (ItemStack stack : new ItemStack[] {new ItemStack(Items.flint_and_steel), new ItemStack(Items.fire_charge, 2), new ItemStack(Items.stick)}) {
				world(server).setBlockState(PLACE, campfire(isLit));
				used.append(use(player, stack)).append(' ');
				world(server).setBlockToAir(PLACE.up());
			}
		}
		for (ItemStack stack : new ItemStack[] {new ItemStack(Items.stone_shovel), new ItemStack(Items.water_bucket)}) {
			world(server).setBlockState(PLACE, campfire(true));
			used.append(use(player, stack)).append(' ');
		}
		LOGGER.info("Lighting tools on one that is out and on a burning one, then a shovel and water: {}", used);
		check(used.toString().equals("1xflintAndSteel@1+ 1xfireball@0+ 1xstick@0- 1xflintAndSteel@1+ 1xfireball@0+ 1xstick@0+ 1xshovelStone@1- 1xbucket@0- "),
				"the campfire (+ or -) and the tools were " + used);
		check(world(server).isAirBlock(PLACE.up()), "the water should be gone");
	}

	/** Dispensers with a flint and steel light it, and otherwise do what they did. */
	private static void checkDispenser(final MinecraftServer server) {
		World world = world(server);
		BlockPos pos = PLACE.west();
		world.setBlockState(pos, Blocks.dispenser.getDefaultState().withProperty(BlockDispenser.FACING, EnumFacing.EAST));
		TileEntityDispenser dispenser = (TileEntityDispenser) world.getTileEntity(pos);
		StringBuilder results = new StringBuilder();
		for (IBlockState before : new IBlockState[] {campfire(false), campfire(true), Blocks.air.getDefaultState()}) {
			world.setBlockState(PLACE, before);
			dispenser.setInventorySlotContents(0, new ItemStack(Items.flint_and_steel));
			Blocks.dispenser.updateTick(world, pos, world.getBlockState(pos), world.rand);
			IBlockState after = world.getBlockState(PLACE);
			ItemStack left = dispenser.getStackInSlot(0);
			results.append(after.getBlock() == ExtraBlocks.CAMPFIRE ? after.getValue(BlockCampfire.LIT) : after.getBlock().getUnlocalizedName())
					.append(left == null ? " gone " : " " + left.getItemDamage() + " ");
		}
		dispenser.clear();
		world.setBlockToAir(pos);
		world.setBlockToAir(PLACE);
		LOGGER.info("A dispenser with a flint and steel before a campfire that is out, one that burns, and air: {}", results);
		check(results.toString().matches("true 1 true [01] tile.fire 1 "), "a dispenser should light a campfire and air, not " + results);
	}

	/** Only burning arrows light it. */
	private static void checkArrow(final ClientGameTestContext context) {
		for (boolean isBurning : new boolean[] {false, true}) {
			context.runOnServer(server -> {
				world(server).setBlockState(PLACE, campfire(false));
				EntityArrow arrow = new EntityArrow(world(server));
				arrow.setPosition(PLACE.getX() + 0.5, PLACE.getY() + 2.0, PLACE.getZ() + 0.5);
				arrow.motionY = -0.5;
				if (isBurning) {
					arrow.setFire(10);
				}
				world(server).spawnEntityInWorld(arrow);
			});
			TestWorld.waitForServer(context, 10);
			boolean isLit = context.computeOnServer(server -> world(server).getBlockState(PLACE).getValue(BlockCampfire.LIT));
			check(isLit == isBurning, "an arrow that is " + (isBurning ? "" : "not ") + "burning left it " + (isLit ? "lit" : "out"));
			context.runOnServer(VersionExtraCampfireGameTest::removeEntities);
		}
	}

	private static void removeEntities(final MinecraftServer server) {
		for (Entity entity : new ArrayList<>(world(server).loadedEntityList)) {
			if (!(entity instanceof EntityPlayerMP)) {
				entity.setDead();
			}
		}
	}

	/** Everything that lies around, by name, and is taken away. */
	private static String dropped(final MinecraftServer server) {
		TreeMap<String, Integer> items = new TreeMap<>();
		for (Entity entity : world(server).loadedEntityList) {
			if (entity instanceof EntityItem && !entity.isDead) {
				ItemStack stack = ((EntityItem) entity).getEntityItem();
				items.merge(stack.getUnlocalizedName() + "@" + stack.getMetadata(), stack.stackSize, Integer::sum);
			}
		}
		removeEntities(server);
		return items.toString();
	}

	/** It takes four pieces of food, each of which is ready after 600 ticks; one that is out lets them cool down. */
	private static void checkCooking(final MinecraftServer server) {
		World world = world(server);
		EntityPlayerMP player = player(server);
		world.setBlockState(PLACE, campfire(true));
		check(use(player, new ItemStack(Items.beef, 3)).equals("2xbeefRaw@0+") && tile(world).food(0).stackSize == 1, "one piece of meat should go on it");
		check(use(player, new ItemStack(Items.stick)).startsWith("1x"), "a stick is no food");
		check(use(player, new ItemStack(Items.iron_ingot)).equals("1xingotIron@0+"), "iron is no food");
		cook(world, 100);
		for (ItemStack food : new ItemStack[] {new ItemStack(Items.potato), new ItemStack(Items.fish, 1, 1), new ItemStack(Items.chicken)}) {
			check(use(player, food).equals("nothing+"), food + " should go on it");
		}
		check(use(player, new ItemStack(Items.beef, 3)).equals("3xbeefRaw@0+"), "a fifth piece should have no place");
		NBTTagCompound tag = new NBTTagCompound();
		tile(world).writeToNBT(tag);
		TileEntityCampfire loaded = new TileEntityCampfire();
		loaded.readFromNBT(tag);
		check(tag.getString("id").equals("version-extra:campfire") && loaded.food(2).getItem() == Items.fish && loaded.food(2).getMetadata() == 1
				&& tag.getIntArray("CookingTimes")[0] == 100, "it should be saved, not " + tag);
		cook(world, 499);
		String early = dropped(server);
		cook(world, 1);
		String first = dropped(server);
		world.setBlockState(PLACE, campfire(false));
		check(tile(world).food(1) != null, "the food should stay on it when it goes out");
		cook(world, 40);
		world.setBlockState(PLACE, campfire(true));
		cook(world, 179);
		String cooled = dropped(server);
		cook(world, 1);
		String rest = dropped(server);
		LOGGER.info("What is ready after 599 and 600 ticks, and the rest, which has cooled for 40 ticks, after 179 more and one more: {} {} {} {}",
				early, first, cooled, rest);
		check(early.equals("{}") && first.equals("{item.beefCooked@0=1}") && cooled.equals("{}")
				&& rest.equals("{item.chickenCooked@0=1, item.fish.salmon.cooked@1=1, item.potatoBaked@0=1}"), "food should take 600 ticks, not give " + early + " "
				+ first + " " + cooled + " " + rest);
		world.setBlockToAir(PLACE);
	}

	private static void cook(final World world, final int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			tile(world).update();
		}
	}

	/** It leaves two charcoal, or itself with Silk Touch, and the food that was on it. */
	private static void checkDrops(final MinecraftServer server) {
		World world = world(server);
		EntityPlayerMP player = player(server);
		StringBuilder drops = new StringBuilder();
		for (boolean isSilk : new boolean[] {false, true}) {
			world.setBlockState(PLACE, campfire(true));
			use(player, new ItemStack(Items.rabbit));
			ItemStack axe = new ItemStack(Items.iron_axe);
			if (isSilk) {
				axe.addEnchantment(Enchantment.silkTouch, 1);
			}
			player.inventory.setInventorySlotContents(player.inventory.currentItem, axe);
			player.theItemInWorldManager.setGameType(WorldSettings.GameType.SURVIVAL);
			player.theItemInWorldManager.tryHarvestBlock(PLACE);
			player.theItemInWorldManager.setGameType(WorldSettings.GameType.CREATIVE);
			player.inventory.clear();
			drops.append(dropped(server)).append(' ');
		}
		check(drops.toString().equals("{item.charcoal@1=2, item.rabbitRaw@0=1} {item.rabbitRaw@0=1, tile.version-extra.campfire@0=1} "),
				"a broken campfire should not leave " + drops);
	}

	/** It hurts who stands on it by 1 without setting them on fire, unless it is out or they resist fire. */
	private static void checkDamage(final ClientGameTestContext context) {
		StringBuilder health = new StringBuilder();
		for (String kind : new String[] {"out", "lit", "resistant"}) {
			int id = context.computeOnServer(server -> {
				world(server).setBlockState(PLACE, campfire(!kind.equals("out")));
				EntityPig pig = new EntityPig(world(server));
				Internals.set(pig, net.minecraft.entity.EntityLiving.class, "persistenceRequired", true);
				pig.tasks.taskEntries.clear();
				if (kind.equals("resistant")) {
					pig.addPotionEffect(new PotionEffect(Potion.fireResistance.id, 1000));
				}
				pig.setPosition(PLACE.getX() + 0.5, PLACE.getY() + 0.4375, PLACE.getZ() + 0.5);
				world(server).spawnEntityInWorld(pig);
				return pig.getEntityId();
			});
			TestWorld.waitForServer(context, 6);
			health.append(context.<String>computeOnServer(server -> {
				EntityPig pig = (EntityPig) world(server).getEntityByID(id);
				return pig.getHealth() + (pig.isBurning() ? " burning " : " ");
			}));
			context.runOnServer(VersionExtraCampfireGameTest::removeEntities);
		}
		LOGGER.info("The health of pigs on a campfire that is out, on a burning one, and with fire resistance: {}", health);
		check(health.toString().equals("10.0 9.0 10.0 "), "only the burning one should hurt, but the pigs have " + health);
	}

	/** The client sees the food where the newer game draws it. */
	private static void checkFood(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			world(server).setBlockToAir(PLACE);
			world(server).setBlockState(PLACE, campfire(false).withProperty(BlockCampfire.FACING, EnumFacing.SOUTH));
		});
		TestWorld.waitForAnswer(context, 2);
		context.runOnServer(server -> {
			for (Item food : new Item[] {Items.beef, Items.potato, Items.chicken, Items.mutton}) {
				use(player(server), new ItemStack(food));
			}
		});
		context.waitFor("the food", client -> tile(client.theWorld) != null && tile(client.theWorld).food(3) != null);
		StringBuilder places = new StringBuilder();
		context.runOnClient(client -> {
			for (EnumFacing facing : new EnumFacing[] {EnumFacing.SOUTH, EnumFacing.WEST}) {
				client.theWorld.setBlockState(PLACE, campfire(false).withProperty(BlockCampfire.FACING, facing));
				for (DrawnItems.DrawnItem drawn : DrawnItems.of(() -> TileEntityRendererDispatcher.instance.renderTileEntityAt(tile(client.theWorld),
						0.0, 0.0, 0.0, 1.0F))) {
					Vec3 middle = ModelView.transform(drawn.place, 0.0, 0.0, 0.0);
					places.append(String.format(Locale.ROOT, "%s %.4f %.4f %.4f; ", drawn.stack.getUnlocalizedName().substring("item.".length()),
							middle.xCoord, middle.yCoord, middle.zCoord));
				}
			}
		});
		LOGGER.info("The food on a campfire to the south and on one to the west: {}", places);
		check(places.toString().equals("beefRaw 0.1875 0.4492 0.1875; potato 0.8125 0.4492 0.1875; chickenRaw 0.8125 0.4492 0.8125; "
				+ "muttonRaw 0.1875 0.4492 0.8125; beefRaw 0.8125 0.4492 0.1875; potato 0.8125 0.4492 0.8125; chickenRaw 0.1875 0.4492 0.8125; "
				+ "muttonRaw 0.1875 0.4492 0.1875; "), "the food should lie in the corners, not at " + places);
		context.runOnServer(server -> world(server).setBlockState(PLACE, campfire(true)));
		context.runCommand("tp @a 3.5 5 0.5 0 45");
		TestWorld.waitForAnswer(context, 40);
		context.takeScreenshot("version-extra-campfire");
		context.runCommand("tp @a 0.5 4 0.5 0 0");
	}

	/** Its smoke rises, for longer above hay; it crackles; and one that goes out lets off much smoke. */
	private static void checkSmoke(final ClientGameTestContext context) {
		StringBuilder rows = new StringBuilder();
		for (boolean isSignal : new boolean[] {false, true}) {
			context.runOnServer(server -> world(server).setBlockState(PLACE.down(), (isSignal ? Blocks.hay_block : Blocks.stone).getDefaultState()));
			TestWorld.waitForAnswer(context, 2);
			List<Integer> lives = new ArrayList<>();
			context.runOnClient(client -> {
				client.effectRenderer.clearEffects(client.theWorld);
				client.theWorld.rand.setSeed(5);
				for (int tick = 0; tick < 200; tick++) {
					tile(client.theWorld).update();
				}
				for (EntityFX smoke : smoke(client)) {
					double y = smoke.posY;
					TextureAtlasSprite picture = (TextureAtlasSprite) Internals.get(smoke, EntityFX.class, "particleIcon");
					check(picture != null && picture.getIconName().startsWith("version-extra:particle/big_smoke_"), "smoke should have a picture, not " + picture);
					int life = 0;
					while (!smoke.isDead) {
						smoke.onUpdate();
						life++;
					}
					lives.add(life);
					check(smoke.posY > y + 4.0, "smoke should rise, not from " + y + " to " + smoke.posY);
				}
			});
			int shortest = lives.stream().mapToInt(Integer::intValue).min().orElse(0);
			int longest = lives.stream().mapToInt(Integer::intValue).max().orElse(0);
			rows.append(String.format("%d puffs that last %d to %d ticks; ", lives.size(), shortest, longest));
			int least = isSignal ? 280 : 80;
			// A tick has a chance of 11 % for 2 or 3 puffs, so 55 are to be expected in 200 ticks.
			check(lives.size() > 25 && lives.size() < 95 && shortest >= least && longest <= least + 51 && longest > least + 30,
					"smoke should last " + least + " ticks and up to 50 more, but there were " + rows);
		}
		LOGGER.info("A campfire on stone and one on hay: {}", rows);
		PlayedSounds.take(context);
		context.runOnClient(client -> {
			Random random = new Random(3);
			for (int tick = 0; tick < 100; tick++) {
				ExtraBlocks.CAMPFIRE.randomDisplayTick(client.theWorld, PLACE, campfire(true), random);
				ExtraBlocks.CAMPFIRE.randomDisplayTick(client.theWorld, PLACE, campfire(false), new Random(tick));
			}
		});
		String heard = PlayedSounds.takeNames(context, "block.");
		check(heard.matches("(campfire.crackle ?){3,20}"), "a burning campfire should crackle now and then, not \"" + heard + "\"");
		int puffs = context.computeOnClient(client -> {
			client.effectRenderer.clearEffects(client.theWorld);
			for (int puff = 0; puff < 20; puff++) {
				VersionExtraMod.proxy.showCampfireSmoke(client.theWorld, PLACE, false, true);
			}
			int smoke = smoke(client).size();
			int all = Integer.parseInt(client.effectRenderer.getStatistics());
			client.effectRenderer.clearEffects(client.theWorld);
			return smoke * 100 + all;
		});
		check(puffs == 2040, "one that goes out should let off 20 puffs and as much ordinary smoke, not " + puffs);
		context.runOnServer(server -> {
			world(server).setBlockToAir(PLACE);
			world(server).setBlockState(PLACE.down(), Blocks.grass.getDefaultState());
			removeEntities(server);
		});
	}

	@SuppressWarnings("unchecked")
	private static List<EntityFX> smoke(final Minecraft client) {
		List<EntityFX> smoke = new ArrayList<>();
		for (List<EntityFX> layer : ((List<EntityFX>[][]) Internals.get(client.effectRenderer, EffectRenderer.class, "fxLayers"))[SMOKE_LAYER]) {
			smoke.addAll(layer);
		}
		return smoke;
	}

	/** The textures move, whether they are the mod's own or the newer game's. */
	private static void checkAnimations(final Minecraft client) {
		StringBuilder frames = new StringBuilder();
		for (String name : new String[] {"campfire_fire", "campfire_log_lit", "campfire_log", "blast_furnace_front_on", "smoker_front_on", "stonecutter_saw"}) {
			TextureAtlasSprite sprite = client.getTextureMapBlocks().getAtlasSprite("version-extra:block/" + name);
			frames.append(sprite.getIconWidth()).append('x').append(sprite.getIconHeight()).append('*').append(sprite.getFrameCount()).append(' ');
		}
		check(frames.toString().equals("16x16*8 16x16*4 16x16*1 16x16*2 16x16*3 16x16*3 "), "the textures should have several frames, not " + frames);
	}
}
