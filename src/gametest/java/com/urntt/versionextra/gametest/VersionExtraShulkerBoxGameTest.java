package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.client.gui.ShulkerBoxScreen;
import com.urntt.versionextra.client.shulker.ShulkerBoxRenderer;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.shulker.BlockShulkerBox;
import com.urntt.versionextra.shulker.ContainerShulkerBox;
import com.urntt.versionextra.shulker.ItemShulkerBox;
import com.urntt.versionextra.shulker.TileEntityShulkerBox;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockHopper;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Slot;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.IHopper;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldSettings;

/** Checks shulker boxes: that they keep what is in them, their lid, their window, and how they look. */
final class VersionExtraShulkerBoxGameTest implements ClientGameTest {
	private static final BlockPos PLACE = new BlockPos(0, 6, 3);
	private static final int LAST_SLOT = 26;
	private static final int HOTBAR = 54;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraShulkerBoxGameTest::checkRecipes);
		context.runOnServer(VersionExtraShulkerBoxGameTest::checkBlock);
		context.runOnServer(VersionExtraShulkerBoxGameTest::checkBreaking);
		context.runOnServer(VersionExtraShulkerBoxGameTest::checkWashing);
		checkMachines(context);
		checkLid(context);
		checkPushing(context);
		checkWindow(context);
		checkLooks(context);
		context.leaveWorld();
	}

	private static ItemStack box(final EnumDyeColor color) {
		return new ItemStack(ExtraBlocks.shulkerBox(color));
	}

	private static Item item(final EnumDyeColor color) {
		return Item.getItemFromBlock(ExtraBlocks.shulkerBox(color));
	}

	private static IBlockState state(final EnumFacing facing) {
		return ExtraBlocks.shulkerBox(null).getDefaultState().withProperty(BlockShulkerBox.FACING, facing);
	}

	private static TileEntityShulkerBox entity(final World world) {
		return (TileEntityShulkerBox) world.getTileEntity(PLACE);
	}

	private static String name(final ItemStack stack) {
		return stack == null ? "-" : Item.itemRegistry.getNameForObject(stack.getItem()).getResourcePath() + (stack.stackSize == 1 ? "" : "*" + stack.stackSize)
				+ (stack.hasDisplayName() ? " \"" + stack.getDisplayName() + "\"" : "") + (stack.getItem() instanceof ItemShulkerBox ? contents(stack) : "");
	}

	private static String contents(final ItemStack box) {
		return ItemShulkerBox.contents(box).stream().map(VersionExtraShulkerBoxGameTest::name).collect(Collectors.joining(",", "(", ")"));
	}

	private static List<EntityItem> items(final World world) {
		return world.loadedEntityList.stream().filter(entity -> entity instanceof EntityItem && !entity.isDead).map(EntityItem.class::cast)
				.collect(Collectors.toList());
	}

	/** What fell down since the last time. */
	private static String takeDropped(final World world) {
		String dropped = items(world).stream().map(item -> name(item.getEntityItem())).sorted().collect(Collectors.joining(" "));
		items(world).forEach(EntityItem::setDead);
		return dropped;
	}

	private static void checkRecipes(final MinecraftServer server) {
		ItemStack shell = new ItemStack(ExtraItems.SHULKER_SHELL);
		checkMade(craft(server, shell, null, null, new ItemStack(Blocks.chest), null, null, shell), item(null), 1);
		ItemStack named = box(null);
		named.setStackDisplayName("Things");
		for (EnumDyeColor color : EnumDyeColor.values()) {
			ItemStack dyed = craft(server, named, new ItemStack(Items.dye, 1, color.getDyeDamage()));
			check(dyed != null && dyed.getItem() == item(color) && dyed.getDisplayName().equals("Things"), "a dyed box should keep its name, but is " + dyed);
		}
		check(box(null).getMaxStackSize() == 1, "boxes should not stack");
	}

	/** Which way it opens, how it is saved, and what it is to tools, pistons, and redstone. */
	private static void checkBlock(final MinecraftServer server) {
		World world = world(server);
		EntityPlayerMP player = player(server);
		for (EnumFacing side : EnumFacing.values()) {
			BlockPos against = PLACE.offset(side.getOpposite());
			world.setBlockState(against, Blocks.stone.getDefaultState());
			ItemStack stack = box(EnumDyeColor.CYAN);
			player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
			check(stack.onItemUse(player, world, against, side, 0.5F, 0.5F, 0.5F), "the box should be placed");
			IBlockState state = world.getBlockState(PLACE);
			check(state.getBlock() == ExtraBlocks.shulkerBox(EnumDyeColor.CYAN) && state.getValue(BlockShulkerBox.FACING) == side,
					"the lid should be away from the block it was placed at, not " + state);
			check(state.getBlock().getStateFromMeta(state.getBlock().getMetaFromState(state)) == state, state + " should be saved");
			world.setBlockToAir(PLACE);
			world.setBlockToAir(against);
		}
		player.inventory.clear();
		world.setBlockState(PLACE, state(EnumFacing.UP));
		Block box = ExtraBlocks.shulkerBox(null);
		check(box.getBlockHardness(world, PLACE) == 2.0F && box.getExplosionResistance(null) == 2.0F && box.getMaterial().isToolNotRequired()
				&& Items.iron_pickaxe.getDigSpeed(new ItemStack(Items.iron_pickaxe), world.getBlockState(PLACE)) > 1.0F, "a box should be as hard as 26.4.1's");
		check(box.isNormalCube(world, PLACE) && !box.isOpaqueCube() && box.isSideSolid(world, PLACE, EnumFacing.EAST)
				&& box.getMobilityFlag() == 1, "a closed box should be like a block that pistons break");
		TileEntityShulkerBox entity = entity(world);
		entity.setInventorySlotContents(LAST_SLOT, new ItemStack(Blocks.dirt, 64));
		check(box.hasComparatorInputOverride() && box.getComparatorInputOverride(world, PLACE) == 1, "a comparator should see what is in it");
		world.setBlockToAir(PLACE);
		check(takeDropped(world).isEmpty(), "what is in a box should not fall out by itself");
	}

	private static void place(final World world, final boolean isFull) {
		world.setBlockState(PLACE, state(EnumFacing.UP));
		if (isFull) {
			entity(world).setInventorySlotContents(3, new ItemStack(Items.apple, 5));
			entity(world).setInventorySlotContents(LAST_SLOT, new ItemStack(Items.bread));
		}
	}

	private static void checkBreaking(final MinecraftServer server) {
		World world = world(server);
		EntityPlayerMP player = player(server);
		StringBuilder dropped = new StringBuilder();
		for (boolean isCreative : new boolean[] {false, true}) {
			for (boolean isFull : new boolean[] {false, true}) {
				place(world, isFull);
				entity(world).setCustomName("Things");
				player.capabilities.isCreativeMode = isCreative;
				player.theItemInWorldManager.setGameType(isCreative ? WorldSettings.GameType.CREATIVE
						: WorldSettings.GameType.SURVIVAL);
				check(player.theItemInWorldManager.tryHarvestBlock(PLACE) && world.isAirBlock(PLACE), "the box should break");
				dropped.append(isCreative ? "creative " : "survival ").append(takeDropped(world)).append("; ");
			}
		}
		player.theItemInWorldManager.setGameType(WorldSettings.GameType.SURVIVAL);
		LOGGER.info("Empty and full boxes that a player breaks drop: {}", dropped);
		check(dropped.toString().equals("survival shulker_box \"Things\"(); survival shulker_box \"Things\"(apple*5,bread); creative ; "
				+ "creative shulker_box \"Things\"(apple*5,bread); "), "a box should fall down with what is in it, not as in " + dropped);

		// Placed again, everything is where it was.
		place(world, true);
		player.theItemInWorldManager.tryHarvestBlock(PLACE);
		ItemStack item = items(world).get(0).getEntityItem().copy();
		takeDropped(world);
		player.inventory.setInventorySlotContents(player.inventory.currentItem, item);
		world.setBlockState(PLACE.down(), Blocks.stone.getDefaultState());
		check(item.onItemUse(player, world, PLACE.down(), EnumFacing.UP, 0.5F, 1.0F, 0.5F), "the box should be placed again");
		check(name(entity(world).getStackInSlot(3)).equals("apple*5") && name(entity(world).getStackInSlot(LAST_SLOT)).equals("bread"),
				"everything should be in its slot again");
		world.setBlockToAir(PLACE.down());
		player.inventory.clear();

		world.setBlockToAir(PLACE);
		for (int explosion = 0; explosion < 5; explosion++) {
			place(world, true);
			world.createExplosion(null, PLACE.getX() + 0.5, PLACE.getY() + 1.5, PLACE.getZ() + 0.5, 3.0F, true);
			// The items that the explosion itself destroys are gone, but it drops the box after that.
			check(world.isAirBlock(PLACE), "the explosion should break the box");
			String left = takeDropped(world);
			check(left.contains("shulker_box(apple*5,bread)"), "an explosion should always leave the box, not " + left);
		}
	}

	private static void checkWashing(final MinecraftServer server) {
		World world = world(server);
		EntityPlayerMP player = player(server);
		StringBuilder log = new StringBuilder();
		for (int level : new int[] {3, 0}) {
			world.setBlockState(PLACE, Blocks.cauldron.getDefaultState().withProperty(BlockCauldron.LEVEL, level));
			ItemStack stack = box(EnumDyeColor.PINK);
			stack.setStackDisplayName("Things");
			player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
			for (int click = 0; click < 2; click++) {
				boolean isUsed = Blocks.cauldron.onBlockActivated(world, PLACE, world.getBlockState(PLACE), player, EnumFacing.UP, 0.5F, 1.0F, 0.5F);
				log.append(isUsed).append(' ').append(name(player.inventory.getCurrentItem())).append(' ')
						.append(world.getBlockState(PLACE).getValue(BlockCauldron.LEVEL)).append("; ");
			}
		}
		LOGGER.info("Clicks with a dyed box on a full cauldron and on an empty one: {}", log);
		check(log.toString().equals("true shulker_box \"Things\"() 2; false shulker_box \"Things\"() 2; false pink_shulker_box \"Things\"() 0; "
				+ "false pink_shulker_box \"Things\"() 0; "), "water should take the color off once, not as in " + log);
		player.inventory.clear();
		world.setBlockToAir(PLACE);
	}

	/** Hoppers fill and empty boxes, dispensers place them, pistons break them, and none goes into another. */
	private static void checkMachines(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			World world = world(server);
			place(world, false);
			world.setBlockState(PLACE.up(), Blocks.hopper.getDefaultState().withProperty(BlockHopper.FACING, EnumFacing.DOWN));
			TileEntityHopper above = (TileEntityHopper) world.getTileEntity(PLACE.up());
			above.setInventorySlotContents(0, box(null));
			above.setInventorySlotContents(1, new ItemStack(Items.apple, 2));
		});
		TestWorld.waitForServer(context, 24);
		String filled = context.computeOnServer(server -> name(entity(world(server)).getStackInSlot(0)) + " " + name(entity(world(server)).getStackInSlot(1)) + " "
				+ name(((IHopper) world(server).getTileEntity(PLACE.up())).getStackInSlot(0)));
		context.runOnServer(server -> world(server).setBlockState(PLACE.down(), Blocks.hopper.getDefaultState().withProperty(BlockHopper.FACING, EnumFacing.DOWN)));
		TestWorld.waitForServer(context, 24);
		String emptied = context.computeOnServer(server -> name(entity(world(server)).getStackInSlot(0)) + " "
				+ name(((IHopper) world(server).getTileEntity(PLACE.down())).getStackInSlot(0)));
		LOGGER.info("A hopper with a box and two apples fills a box with {}, and one below leaves {}", filled, emptied);
		check(filled.equals("apple*2 - shulker_box()"), "only the apples should go in, but there is " + filled);
		check(emptied.equals("- apple*2"), "the apples should go out again, but there is " + emptied);

		context.runOnServer(server -> {
			World world = world(server);
			((IHopper) world.getTileEntity(PLACE.up())).clear();
			((IHopper) world.getTileEntity(PLACE.down())).clear();
			world.setBlockToAir(PLACE.up());
			world.setBlockToAir(PLACE.down());
			world.setBlockToAir(PLACE);
			StringBuilder facings = new StringBuilder();
			for (Block below : new Block[] {Blocks.air, Blocks.stone}) {
				world.setBlockState(PLACE.down(), below.getDefaultState());
				world.setBlockState(PLACE.west(), Blocks.dispenser.getDefaultState().withProperty(BlockDispenser.FACING, EnumFacing.EAST));
				ItemStack box = box(EnumDyeColor.RED);
				box.setStackDisplayName("Things");
				TileEntityDispenser dispenser = (TileEntityDispenser) world.getTileEntity(PLACE.west());
				dispenser.setInventorySlotContents(0, box);
				Blocks.dispenser.updateTick(world, PLACE.west(), world.getBlockState(PLACE.west()), new Random());
				IBlockState state = world.getBlockState(PLACE);
				check(state.getBlock() == ExtraBlocks.shulkerBox(EnumDyeColor.RED) && dispenser.getStackInSlot(0) == null
						&& entity(world).getName().equals("Things"), "the dispenser should place the box with its name, not " + state);
				facings.append(state.getValue(BlockShulkerBox.FACING)).append(' ');
				// A second one has no place.
				dispenser.setInventorySlotContents(0, box(null));
				Blocks.dispenser.updateTick(world, PLACE.west(), world.getBlockState(PLACE.west()), new Random());
				check(world.getBlockState(PLACE) == state && dispenser.getStackInSlot(0) != null, "the dispenser should keep a box without a place");
				dispenser.clear();
				world.setBlockToAir(PLACE);
				world.setBlockToAir(PLACE.west());
				world.setBlockToAir(PLACE.down());
			}
			check(facings.toString().equals("east up "), "it should open away from the dispenser or from the ground, not " + facings);
			takeDropped(world);
			place(world, true);
			world.setBlockState(PLACE.west(), Blocks.piston.getDefaultState().withProperty(BlockPistonBase.FACING, EnumFacing.EAST));
			world.setBlockState(PLACE.west().up(), Blocks.redstone_block.getDefaultState());
		});
		TestWorld.waitForServer(context, 5);
		String broken = context.computeOnServer(server -> takeDropped(world(server)));
		check(broken.equals("shulker_box(apple*5,bread)"), "a piston should break the box into itself, not " + broken);
		context.runOnServer(server -> {
			world(server).setBlockToAir(PLACE.west().up());
			world(server).setBlockToAir(PLACE.west());
		});
		TestWorld.waitForServer(context, 5);
		context.runOnServer(server -> BlockPos.getAllInBox(PLACE.west(), PLACE.east()).forEach(world(server)::setBlockToAir));
	}

	private static void open(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			player.theItemInWorldManager.activateBlockOrUseItem(player, world(server), player.getHeldItem(), PLACE, EnumFacing.UP, 0.5F, 1.0F, 0.5F);
		});
	}

	private static boolean isOpen(final ClientGameTestContext context) {
		return context.computeOnServer(server -> player(server).openContainer instanceof ContainerShulkerBox);
	}

	private static void close(final ClientGameTestContext context) {
		context.runOnClient(client -> client.thePlayer.closeScreen());
	}

	private static String height(final World world) {
		AxisAlignedBB shape = ExtraBlocks.shulkerBox(null).getCollisionBoundingBox(world, PLACE, world.getBlockState(PLACE));
		return String.format("%.2f", shape.maxY - PLACE.getY());
	}

	/** The lid needs half a second for its way, stays open while anyone looks into it, and is solid. */
	private static void checkLid(final ClientGameTestContext context) {
		context.runOnServer(server -> place(world(server), true));
		TestWorld.waitForAnswer(context, 2);
		PlayedSounds.take(context);
		List<String> opening = TickLog.of(context, 13, server -> {
			IBlockState state = world(server).getBlockState(PLACE);
			state.getBlock().onBlockActivated(world(server), PLACE, state, player(server), EnumFacing.UP, 0.5F, 1.0F, 0.5F);
		}, server -> height(world(server)));
		TestWorld.waitForAnswer(context, 2);
		String shown = context.computeOnClient(client -> height(client.theWorld));
		String isSolid = context.computeOnServer(server -> {
			Block box = ExtraBlocks.shulkerBox(null);
			return box.isNormalCube(world(server), PLACE) + " " + box.isSideSolid(world(server), PLACE, EnumFacing.EAST) + " "
					+ box.isSideSolid(world(server), PLACE, EnumFacing.DOWN);
		});
		close(context);
		TestWorld.waitForAnswer(context, 14);
		String closed = context.computeOnClient(client -> height(client.theWorld)) + " " + context.computeOnServer(server -> height(world(server)));
		String heard = PlayedSounds.takeNames(context, "block.shulker_box.");
		LOGGER.info("The top of an opening box: {}, on the client {}, after closing it {}, heard {}", opening, shown, closed, heard);
		check(String.join(" ", opening).contains("1.05 1.10 1.15 1.20 1.25 1.30 1.35 1.40 1.45 1.50 1.50"), "the lid should take ten ticks, not " + opening);
		check(shown.equals("1.50") && closed.equals("1.00 1.00"), "the client should show the same, not " + shown + " and " + closed);
		check(isSolid.equals("false false true"), "only the bottom of an open box should be solid, not " + isSolid);
		check(heard.equals("open close"), "opening and closing should be heard once each, not \"" + heard + "\"");

		// Without room for the lid, it stays shut; half a block of room is enough.
		context.runOnServer(server -> world(server).setBlockState(PLACE.up(), Blocks.stone.getDefaultState()));
		open(context);
		check(!isOpen(context), "a box below a block should not open");
		context.runOnServer(server -> world(server).setBlockState(PLACE.up(), Blocks.stone_slab.getDefaultState()
				.withProperty(BlockSlab.HALF, BlockSlab.EnumBlockHalf.TOP)));
		open(context);
		check(isOpen(context), "a box below an upper slab should open");
		close(context);
		context.runOnServer(server -> world(server).setBlockToAir(PLACE.up()));
		context.runCommand("gamemode spectator @a");
		TestWorld.waitForAnswer(context, 3);
		PlayedSounds.take(context);
		open(context);
		TestWorld.waitForAnswer(context, 13);
		check(isOpen(context), "a spectator should look into it");
		String lid = context.computeOnServer(server -> height(world(server)));
		String sounds = PlayedSounds.takeNames(context, "");
		check(lid.equals("1.00") && sounds.isEmpty(), "a spectator should not open the lid, whose top is at " + lid + ", with the sounds \"" + sounds + "\"");
		close(context);
		context.runCommand("gamemode survival @a");
		context.runCommand("tp @a 0.5 4 0.5 0 0");
		TestWorld.waitForAnswer(context, 3);
	}

	/** The lid takes along whoever is in its way, and is solid to every side. */
	private static void checkPushing(final ClientGameTestContext context) {
		StringBuilder pushed = new StringBuilder();
		StringBuilder solid = new StringBuilder();
		for (EnumFacing side : EnumFacing.values()) {
			int pig = context.computeOnServer(server -> {
				World world = world(server);
				world.setBlockState(PLACE, state(side));
				EntityPig created = new EntityPig(world);
				created.setAIMoveSpeed(0.0F);
				created.tasks.taskEntries.clear();
				double y = side == EnumFacing.UP ? 1.0 : side == EnumFacing.DOWN ? -created.height : 0.0;
				created.setPosition(PLACE.getX() + 0.5 + side.getFrontOffsetX() * 0.95, PLACE.getY() + y, PLACE.getZ() + 0.5 + side.getFrontOffsetZ() * 0.95);
				if (side != EnumFacing.UP && side != EnumFacing.DOWN) {
					world.setBlockState(PLACE.offset(side).down(), Blocks.stone.getDefaultState());
				}
				world.spawnEntityInWorld(created);
				return created.getEntityId();
			});
			double[] before = place(context, pig);
			double highest = side == EnumFacing.UP ? TickLog.of(context, 13, VersionExtraShulkerBoxGameTest::activate, server -> String.valueOf(world(server)
					.getEntityByID(pig).posY)).stream().mapToDouble(Double::parseDouble).max().getAsDouble() : 0.0;
			if (side != EnumFacing.UP) {
				open(context);
				TestWorld.waitForServer(context, 13);
			}
			double[] after = place(context, pig);
			double way = side == EnumFacing.UP ? highest - before[1] : (after[0] - before[0]) * side.getFrontOffsetX() + (after[2] - before[2]) * side.getFrontOffsetZ();
			pushed.append(side).append(String.format(" %.1f ", way));
			// How far something small gets that comes from the side of the lid, 0.25 from the closed box.
			solid.append(side).append(' ').append(context.<String>computeOnServer(server -> {
				World world = world(server);
				world.getEntityByID(pig).setDead();
				AxisAlignedBB small = new AxisAlignedBB(-0.05, -0.05, -0.05, 0.05, 0.05, 0.05).offset(PLACE.getX() + 0.5 + side.getFrontOffsetX() * 0.75,
						PLACE.getY() + 0.5 + side.getFrontOffsetY() * 0.75, PLACE.getZ() + 0.5 + side.getFrontOffsetZ() * 0.75);
				int now = world.getCollidingBoundingBoxes(player(server), small).size();
				int beyond = world.getCollidingBoundingBoxes(player(server), small.offset(side.getFrontOffsetX() * 0.35, side.getFrontOffsetY() * 0.35,
						side.getFrontOffsetZ() * 0.35)).size();
				return now + "/" + beyond;
			})).append(' ');
			close(context);
			TestWorld.waitForServer(context, 13);
			context.runOnServer(server -> {
				world(server).setBlockToAir(PLACE);
				world(server).setBlockToAir(PLACE.offset(side).down());
				takeDropped(world(server));
			});
		}
		LOGGER.info("How far an opening lid takes a pig: {}, and in how many boxes something in its place is, and beyond it: {}", pushed, solid);
		// The newer game pushes twice as far as the lid moves.
		check(pushed.toString().matches("down 0.0 up 0.[56] north 1.[01] south 1.[01] west 1.[01] east 1.[01] "), "the lid should push a pig a whole block"
				+ " to the side, not " + pushed);
		check(solid.toString().equals("down 1/0 up 1/0 north 1/0 south 1/0 west 1/0 east 1/0 "), "an open lid should be solid once, not " + solid);
	}

	private static void activate(final MinecraftServer server) {
		IBlockState state = world(server).getBlockState(PLACE);
		state.getBlock().onBlockActivated(world(server), PLACE, state, player(server), EnumFacing.UP, 0.5F, 1.0F, 0.5F);
	}

	private static double[] place(final ClientGameTestContext context, final int entity) {
		return context.computeOnServer(server -> {
			Entity found = world(server).getEntityByID(entity);
			return new double[] {found.posX, found.posY, found.posZ};
		});
	}

	private static String slots(final EntityPlayer player) {
		StringBuilder text = new StringBuilder("mouse ").append(name(player.inventory.getItemStack()));
		for (Slot slot : player.openContainer.inventorySlots) {
			if (slot.getHasStack()) {
				text.append(", ").append(slot.slotNumber).append(' ').append(name(slot.getStack()));
			}
		}
		return text.toString();
	}

	private static String slots(final ClientGameTestContext context) {
		TestWorld.waitForAnswer(context, 2);
		String server = context.computeOnServer(running -> slots(player(running)));
		String client = context.computeOnClient(running -> slots(running.thePlayer));
		check(server.equals(client), "the client should not show " + client + " for " + server);
		return server;
	}

	private static void click(final ClientGameTestContext context, final int slot, final int mode) {
		context.runOnClient(client -> client.playerController.windowClick(client.thePlayer.openContainer.windowId, slot, 0, mode, client.thePlayer));
	}

	private static void checkWindow(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			place(world(server), true);
			player(server).inventory.clear();
			player(server).inventory.mainInventory[0] = box(EnumDyeColor.RED);
			player(server).inventory.mainInventory[1] = new ItemStack(Blocks.dirt, 7);
		});
		TestWorld.waitForAnswer(context, 2);
		context.runOnClient(client -> client.playerController.onPlayerRightClick(client.thePlayer, client.theWorld, null, PLACE, EnumFacing.UP,
				new Vec3(PLACE).addVector(0.5, 1.0, 0.5)));
		context.waitFor("the window", client -> client.currentScreen instanceof ShulkerBoxScreen);
		TestWorld.waitForAnswer(context, 12);
		context.moveCursor(0, 0);
		context.takeScreenshot("version-extra-shulker-box-window");
		String texts = context.computeOnClient(client -> DrawnTexts.of(() -> client.currentScreen.drawScreen(0, 0, 0.0F))).toString();
		check(texts.contains("Shulker Box") && texts.contains("Inventory"), "the window should have its titles, not " + texts);
		StringBuilder log = new StringBuilder(slots(context));
		click(context, HOTBAR, 1);
		click(context, HOTBAR + 1, 1);
		log.append("; ").append(slots(context));
		click(context, HOTBAR, 0);
		click(context, 5, 0);
		log.append("; ").append(slots(context));
		click(context, HOTBAR, 0);
		click(context, 3, 1);
		log.append("; ").append(slots(context));
		LOGGER.info("The window of a shulker box before, after shift-clicks on a box and dirt, after a click with the box, and after a shift-click on apples: {}", log);
		check(log.toString().equals("mouse -, 3 apple*5, 26 bread, 54 red_shulker_box(), 55 dirt*7; mouse -, 0 dirt*7, 3 apple*5, 26 bread, 54 red_shulker_box(); "
				+ "mouse red_shulker_box(), 0 dirt*7, 3 apple*5, 26 bread; mouse -, 0 dirt*7, 26 bread, 54 red_shulker_box(), 62 apple*5"),
				"a box should not go into another, and the rest should, not as in " + log);
		close(context);
		TestWorld.waitForAnswer(context, 14);
	}

	/** The item tells what is in it, and the lid is drawn where it is, turned by three quarters. */
	private static void checkLooks(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			World world = world(server);
			for (int slot = 0; slot < 7; slot++) {
				entity(world).setInventorySlotContents(slot, new ItemStack(Items.apple, slot + 1));
			}
			player(server).theItemInWorldManager.tryHarvestBlock(PLACE);
			ItemStack item = items(world).get(0).getEntityItem().copy();
			takeDropped(world);
			player(server).inventory.clear();
			player(server).inventory.mainInventory[0] = item;
		});
		TestWorld.waitForAnswer(context, 2);
		String tooltip = context.computeOnClient(client -> client.thePlayer.inventory.mainInventory[0].getTooltip(client.thePlayer, false).stream()
				.map(EnumChatFormatting::getTextWithoutFormattingCodes).collect(Collectors.joining("|")));
		LOGGER.info("The tooltip of a box with 8 stacks: {}", tooltip);
		check(tooltip.equals("Shulker Box|1 x Apple|2 x Apple|3 x Apple|4 x Apple|5 x Apple|and 3 more..."), "the item should list five stacks, not " + tooltip);

		StringBuilder tops = new StringBuilder();
		for (EnumFacing side : EnumFacing.values()) {
			context.runOnServer(server -> world(server).setBlockState(PLACE, state(side)));
			TestWorld.waitForAnswer(context, 2);
			tops.append(drawn(context)).append("; ");
		}
		context.runOnServer(server -> world(server).setBlockState(PLACE, state(EnumFacing.WEST)));
		open(context);
		TestWorld.waitForAnswer(context, 13);
		tops.append(drawn(context));
		close(context);
		TestWorld.waitForAnswer(context, 13);
		LOGGER.info("Where the top of the lid is drawn, how far it is turned, and from which texture: {}", tops);
		check(tops.toString().equals("0.5 0.0 0.5, 0; 0.5 1.0 0.5, 0; 0.5 0.5 0.0, 0; 0.5 0.5 1.0, 0; 0.0 0.5 0.5, 0; 1.0 0.5 0.5, 0; -0.5 0.5 0.5, 270"),
				"the lid should be where its shape is, not at " + tops);

		// For a look at all of them.
		context.runOnServer(server -> {
			World world = world(server);
			world.setBlockToAir(PLACE);
			int index = 0;
			for (EnumDyeColor color : EnumDyeColor.values()) {
				world.setBlockState(new BlockPos(index % 8 - 4, 4 + index / 8 * 2, 6), ExtraBlocks.shulkerBox(color).getDefaultState()
						.withProperty(BlockShulkerBox.FACING, EnumFacing.getFront(index % 6)));
				player(server).inventory.mainInventory[index % 9] = box(color);
				index++;
			}
			world.setBlockState(PLACE.down(2), state(EnumFacing.UP));
		});
		TestWorld.waitForAnswer(context, 3);
		context.runOnServer(server -> {
			BlockPos near = PLACE.down(2);
			ExtraBlocks.shulkerBox(null).onBlockActivated(world(server), near, world(server).getBlockState(near), player(server), EnumFacing.UP, 0.5F, 1.0F, 0.5F);
		});
		TestWorld.waitForAnswer(context, 5);
		context.runOnClient(client -> client.currentScreen = null);
		context.takeScreenshot("version-extra-shulker-boxes");
		context.runOnClient(client -> client.thePlayer.closeScreen());
		TestWorld.waitForAnswer(context, 13);
		context.runOnServer(server -> player(server).inventory.clear());
	}

	/** Where in the block the middle of the lid's top is drawn, and how far the lid is turned. */
	private static String drawn(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			TileEntityShulkerBox box = entity(client.theWorld);
			TileEntitySpecialRenderer<TileEntityShulkerBox> renderer = TileEntityRendererDispatcher.instance.getSpecialRenderer(box);
			Object lid = Internals.get(renderer, ShulkerBoxRenderer.class, "lid");
			StringBuilder drawn = new StringBuilder();
			Internals.set(renderer, ShulkerBoxRenderer.class, "lid", new ModelRenderer(new ModelBase() {
			}) {
				@Override
				public void render(final float scale) {
					// The lid is 16 pixels high from where it turns, and up is down in models.
					Vec3 top = ModelView.transform(ModelView.current(), 0.0, (this.rotationPointY - 16.0F) * scale, 0.0);
					drawn.append(rounded(top.xCoord)).append(' ').append(rounded(top.yCoord)).append(' ').append(rounded(top.zCoord)).append(", ")
							.append(Math.round(Math.toDegrees(this.rotateAngleY)));
				}
			});
			List<String> textures = DrawnTextures.of(() -> ModelView.of(() -> renderer.renderTileEntityAt(box, 0.0, 0.0, 0.0, 1.0F, -1)));
			Internals.set(renderer, ShulkerBoxRenderer.class, "lid", lid);
			check(textures.toString().equals("[textures/entity/shulker/shulker.png]"), "a box without a color should have its own texture, not " + textures);
			return drawn.toString();
		});
	}

	/** Without a zero that has a sign. */
	private static double rounded(final double value) {
		return Math.round(value * 10.0) / 10.0;
	}
}
