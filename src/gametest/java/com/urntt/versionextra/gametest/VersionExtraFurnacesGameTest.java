package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.furnace.BlockFastFurnace;
import com.urntt.versionextra.furnace.ContainerFastFurnace;
import com.urntt.versionextra.furnace.FastFurnace;
import com.urntt.versionextra.furnace.TileEntityFastFurnace;
import com.urntt.versionextra.item.ExtraItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.gui.inventory.GuiFurnace;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ContainerPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

/** Checks the blast furnace and the smoker: what they take, how fast they are, and their windows. */
final class VersionExtraFurnacesGameTest implements ClientGameTest {
	private static final BlockPos PLACE = new BlockPos(0, 4, 3);
	private static final int FURNACE_SLOTS = 3;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraFurnacesGameTest::checkRecipes);
		context.runOnServer(VersionExtraFurnacesGameTest::checkTaken);
		context.runOnServer(VersionExtraFurnacesGameTest::checkBlock);
		checkSpeed(context);
		context.runOnServer(VersionExtraFurnacesGameTest::checkSlots);
		checkWindow(context);
		checkLooks(context);
		context.leaveWorld();
	}

	private static Block block(final FastFurnace kind) {
		return kind == FastFurnace.SMOKER ? ExtraBlocks.SMOKER : ExtraBlocks.BLAST_FURNACE;
	}

	private static void checkRecipes(final MinecraftServer server) {
		ItemStack iron = new ItemStack(Items.iron_ingot);
		ItemStack stone = new ItemStack(Blocks.stone);
		ItemStack furnace = new ItemStack(Blocks.furnace);
		checkMade(craft(server, iron, iron, iron, iron, furnace, iron, stone, stone, stone), Item.getItemFromBlock(ExtraBlocks.BLAST_FURNACE), 1);
		ItemStack granite = new ItemStack(Blocks.stone, 1, 1);
		check(craft(server, iron, iron, iron, iron, furnace, iron, granite, granite, granite) == null, "granite should not make a blast furnace");
		ItemStack oak = new ItemStack(Blocks.log);
		ItemStack acacia = new ItemStack(Blocks.log2);
		checkMade(craft(server, null, oak, null, acacia, furnace, oak, null, acacia), Item.getItemFromBlock(ExtraBlocks.SMOKER), 1);
	}

	/** Of all that a furnace takes, the blast furnace takes ores and metals, and the smoker takes food. */
	private static void checkTaken(final MinecraftServer server) {
		StringBuilder taken = new StringBuilder();
		for (FastFurnace kind : FastFurnace.values()) {
			taken.append(FurnaceRecipes.instance().getSmeltingList().keySet().stream().filter(input -> kind.resultOf(sample(input)) != null)
					.map(input -> sample(input).getUnlocalizedName().replaceAll("^(item|tile)\\.(version-extra\\.)?", "")).distinct().sorted()
					.collect(Collectors.joining(" "))).append("; ");
		}
		LOGGER.info("What the blast furnace and the smoker take: {}", taken);
		check(taken.toString().equals("ancient_debris copper_axe copper_boots copper_chestplate copper_helmet copper_hoe copper_horse_armor "
				+ "copper_leggings copper_pickaxe copper_shovel copper_spear copper_sword netherquartz oreCoal oreDiamond oreEmerald oreGold oreIron oreLapis "
				+ "oreRedstone raw_copper raw_gold raw_iron; beefRaw chickenRaw fish.cod.raw fish.salmon.raw muttonRaw porkchopRaw potato rabbitRaw; "),
				"they should take what they do in the newer game, not " + taken);
		// Another mod may let furnaces turn food into something else.
		ItemStack apple = new ItemStack(Items.apple);
		FurnaceRecipes.instance().getSmeltingList().put(apple, new ItemStack(Items.coal));
		check(FastFurnace.SMOKER.resultOf(apple) == null, "a smoker should only make food");
		FurnaceRecipes.instance().getSmeltingList().remove(apple);
		check(FastFurnace.SMOKER.resultOf(null) == null && FastFurnace.SMOKER.resultOf(new ItemStack(Items.apple)) == null, "nothing comes of nothing");
	}

	/** Recipes for every kind of an item have a number that no item has. */
	private static ItemStack sample(final ItemStack input) {
		return input.getMetadata() == Short.MAX_VALUE ? new ItemStack(input.getItem()) : input;
	}

	private static void checkBlock(final MinecraftServer server) {
		World world = world(server);
		EntityPlayerMP player = player(server);
		for (FastFurnace kind : FastFurnace.values()) {
			Block block = block(kind);
			StringBuilder facings = new StringBuilder();
			for (int yaw = 0; yaw < 360; yaw += 90) {
				player.rotationYaw = yaw;
				ItemStack stack = new ItemStack(block).setStackDisplayName("Hot");
				player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
				check(stack.onItemUse(player, world, PLACE.down(), EnumFacing.UP, 0.5F, 1.0F, 0.5F), "the furnace should be placed");
				IBlockState state = world.getBlockState(PLACE);
				facings.append(state.getValue(BlockFastFurnace.FACING)).append(' ');
				check(furnace(server).getName().equals("Hot"), "it should keep its name");
				int dark = block.getLightValue(world, PLACE);
				world.setBlockState(PLACE, state.withProperty(BlockFastFurnace.LIT, true));
				check(dark == 0 && block.getLightValue(world, PLACE) == 13, "only a burning one should give light");
				for (boolean isLit : new boolean[] {false, true}) {
					IBlockState saved = state.withProperty(BlockFastFurnace.LIT, isLit);
					check(block.getStateFromMeta(block.getMetaFromState(saved)) == saved, saved + " should be saved");
				}
				world.setBlockToAir(PLACE);
			}
			check(facings.toString().equals("north east south west "), "it should face the player, not " + facings);
			check(block.getBlockHardness(world, PLACE) == 3.5F && block.getHarvestTool(block.getDefaultState()).equals("pickaxe")
					&& !block.getMaterial().isToolNotRequired(), "it should need a pickaxe");
		}
		player.inventory.clear();
		player.rotationYaw = 0.0F;
	}

	private static TileEntityFastFurnace furnace(final MinecraftServer server) {
		return (TileEntityFastFurnace) world(server).getTileEntity(PLACE);
	}

	private static void place(final MinecraftServer server, final FastFurnace kind, final ItemStack input, final ItemStack fuel) {
		world(server).setBlockToAir(PLACE);
		world(server).setBlockState(PLACE, block(kind).getDefaultState());
		furnace(server).setInventorySlotContents(TileEntityFastFurnace.INPUT, input);
		furnace(server).setInventorySlotContents(TileEntityFastFurnace.FUEL, fuel);
	}

	private static int count(final MinecraftServer server, final int slot) {
		ItemStack stack = furnace(server).getStackInSlot(slot);
		return stack == null ? 0 : stack.stackSize;
	}

	/** An item takes 100 ticks, fuel lasts half as long, and without fuel the progress shrinks by 2 each tick. */
	private static void checkSpeed(final ClientGameTestContext context) {
		for (FastFurnace kind : FastFurnace.values()) {
			ItemStack input = kind == FastFurnace.SMOKER ? new ItemStack(Items.beef, 2) : new ItemStack(ExtraItems.RAW_IRON, 2);
			List<String> made = TickLog.of(context, 230, server -> place(server, kind, input, new ItemStack(Items.coal, 2)),
					server -> count(server, TileEntityFastFurnace.OUTPUT) + " " + world(server).getBlockState(PLACE).getValue(BlockFastFurnace.LIT));
			int first = made.indexOf("1 true") + 1;
			int second = made.indexOf("2 true") + 1;
			String rest = context.computeOnServer(server -> furnace(server).getStackInSlot(TileEntityFastFurnace.OUTPUT).getUnlocalizedName() + " "
					+ count(server, TileEntityFastFurnace.FUEL) + " " + furnace(server).getField(1) + " " + furnace(server).getField(2));
			LOGGER.info("A {} makes the first item in tick {} and the second in tick {}, and then holds {}", kind, first, second, rest);
			check(first == 100 && second == 200, "an item should take 100 ticks, but they were there after " + first + " and " + second);
			check(rest.equals((kind == FastFurnace.SMOKER ? "item.beefCooked" : "item.ingotIron") + " 1 800 0"), "one coal should burn for 800 ticks, not "
					+ rest);
		}
		// A stick lasts for 50 ticks. In that time, half of an item gets ready, which is gone 25 ticks later.
		List<Integer> progress = TickLog.of(context, 85, server -> place(server, FastFurnace.SMOKER, new ItemStack(Items.potato), new ItemStack(Items.stick)),
				server -> String.valueOf(furnace(server).getField(2))).stream().map(Integer::valueOf).collect(Collectors.toList());
		int highest = progress.stream().mapToInt(Integer::intValue).max().getAsInt();
		int top = progress.indexOf(highest);
		LOGGER.info("The progress with a stick rises to {} and falls to {} and {}", highest, progress.get(top + 1), progress.get(top + 2));
		check(highest == 50 && progress.get(top + 1) == 48 && progress.get(top + 2) == 46 && progress.get(progress.size() - 1) == 0,
				"the progress should rise to 50 and then shrink by 2 each tick, not " + progress);
		check(context.computeOnServer(server -> !world(server).getBlockState(PLACE).getValue(BlockFastFurnace.LIT)
				&& count(server, TileEntityFastFurnace.INPUT) == 1), "it should be out, with the potato still in it");
		// More of the same goes on, something else starts anew.
		context.runOnServer(server -> place(server, FastFurnace.SMOKER, new ItemStack(Items.beef), new ItemStack(Items.coal)));
		TestWorld.waitForServer(context, 10);
		String exchanged = context.computeOnServer(server -> {
			int before = furnace(server).getField(2);
			furnace(server).setInventorySlotContents(TileEntityFastFurnace.INPUT, new ItemStack(Items.beef, 2));
			int more = furnace(server).getField(2);
			furnace(server).setInventorySlotContents(TileEntityFastFurnace.INPUT, new ItemStack(Items.potato));
			return (before >= 10) + " " + (more == before) + " " + furnace(server).getField(2);
		});
		check(exchanged.equals("true true 0"), "only another item should start anew, not " + exchanged);
		// What it does not take lies there without using up fuel.
		context.runOnServer(server -> place(server, FastFurnace.SMOKER, new ItemStack(ExtraItems.RAW_IRON), new ItemStack(Items.coal)));
		TestWorld.waitForServer(context, 3);
		check(context.computeOnServer(server -> count(server, TileEntityFastFurnace.FUEL) == 1), "a smoker should not burn coal for iron");
	}

	/** Hoppers above, beside, and below reach what they do in a furnace; comparators measure it; it is saved and falls out. */
	private static void checkSlots(final MinecraftServer server) {
		place(server, FastFurnace.SMOKER, null, null);
		TileEntityFastFurnace smoker = furnace(server);
		StringBuilder put = new StringBuilder();
		for (EnumFacing side : new EnumFacing[] {EnumFacing.UP, EnumFacing.EAST, EnumFacing.DOWN}) {
			IItemHandler handler = smoker.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side);
			for (ItemStack stack : new ItemStack[] {new ItemStack(Items.beef), new ItemStack(Items.coal)}) {
				boolean isTaken = IntStream.range(0, handler.getSlots()).anyMatch(slot -> handler.insertItem(slot, stack.copy(), true) == null);
				put.append(isTaken ? "+" : "-");
			}
			put.append(' ');
		}
		// As in vanilla, everything goes in from above, only fuel from the side, and fuel from below.
		check(put.toString().equals("++ -+ -+ "), "meat and coal should go in from above, the side, and below as in a furnace, not " + put);
		smoker.setInventorySlotContents(TileEntityFastFurnace.FUEL, new ItemStack(Items.coal));
		smoker.setInventorySlotContents(TileEntityFastFurnace.OUTPUT, new ItemStack(Items.cooked_beef, 3));
		boolean canTakeCoal = smoker.canExtractItem(TileEntityFastFurnace.FUEL, new ItemStack(Items.coal), EnumFacing.DOWN);
		boolean canTakeBucket = smoker.canExtractItem(TileEntityFastFurnace.FUEL, new ItemStack(Items.bucket), EnumFacing.DOWN);
		boolean canTakeSteak = smoker.canExtractItem(TileEntityFastFurnace.OUTPUT, new ItemStack(Items.cooked_beef), EnumFacing.DOWN);
		check(!canTakeCoal && canTakeBucket && canTakeSteak, "from below, one should get empty buckets and what is ready");
		check(ExtraBlocks.SMOKER.getComparatorInputOverride(world(server), PLACE) == 1, "a comparator should see that there is something in it");
		NBTTagCompound tag = new NBTTagCompound();
		smoker.writeToNBT(tag);
		TileEntityFastFurnace loaded = new TileEntityFastFurnace();
		loaded.readFromNBT(tag);
		check(tag.getString("id").equals("version-extra:fast_furnace") && loaded.getGuiID().equals("version-extra:smoker")
				&& loaded.getStackInSlot(TileEntityFastFurnace.OUTPUT).stackSize == 3, "a smoker should be saved, not " + tag);
		world(server).loadedEntityList.stream().filter(EntityItem.class::isInstance).forEach(item -> item.setDead());
		world(server).setBlockToAir(PLACE);
		int dropped = world(server).loadedEntityList.stream().filter(item -> item instanceof EntityItem && !item.isDead)
				.mapToInt(item -> ((EntityItem) item).getEntityItem().stackSize).sum();
		check(dropped == 4, "the coal and 3 steaks should fall out, not " + dropped + " items");
		world(server).loadedEntityList.stream().filter(EntityItem.class::isInstance).forEach(item -> item.setDead());
	}

	/** Their windows are a furnace's with their names, and a shift-click knows what they take. */
	private static void checkWindow(final ClientGameTestContext context) {
		for (FastFurnace kind : FastFurnace.values()) {
			context.runOnServer(server -> {
				place(server, kind, null, null);
				// The player could pick up what fell out of the last one.
				world(server).loadedEntityList.stream().filter(EntityItem.class::isInstance).forEach(item -> item.setDead());
				player(server).inventory.clear();
				player(server).inventory.mainInventory[0] = new ItemStack(Items.beef, 3);
				player(server).inventory.mainInventory[1] = new ItemStack(ExtraItems.RAW_IRON, 3);
				player(server).inventory.mainInventory[2] = new ItemStack(Items.coal, 3);
			});
			TestWorld.waitForAnswer(context, 3);
			context.runOnClient(client -> client.playerController.onPlayerRightClick(client.thePlayer, client.theWorld, null, PLACE, EnumFacing.UP,
					new Vec3(PLACE).addVector(0.5, 1.0, 0.5)));
			context.waitFor("the window", client -> client.currentScreen instanceof GuiFurnace
					&& client.thePlayer.openContainer instanceof ContainerFastFurnace);
			TestWorld.waitForAnswer(context, 2);
			String texts = context.computeOnClient(client -> DrawnTexts.of(() -> client.currentScreen.drawScreen(0, 0, 0.0F))).toString();
			check(texts.contains(kind == FastFurnace.SMOKER ? "Smoker" : "Blast Furnace"), "the window should have its name, not " + texts);
			for (int hotbar = 0; hotbar < 3; hotbar++) {
				int slot = FURNACE_SLOTS + 27 + hotbar;
				context.runOnClient(client -> client.playerController.windowClick(client.thePlayer.openContainer.windowId, slot, 0, 1, client.thePlayer));
				TestWorld.waitForAnswer(context, 3);
			}
			TestWorld.waitForAnswer(context, 20);
			context.takeScreenshot("version-extra-" + (kind == FastFurnace.SMOKER ? "smoker" : "blast-furnace"));
			String server = context.computeOnServer(running -> contents(player(running).openContainer.inventorySlots.stream()
					.map(slot -> slot.getStack()).collect(Collectors.toList())));
			String client = context.computeOnClient(running -> contents(running.thePlayer.openContainer.inventorySlots.stream()
					.map(slot -> slot.getStack()).collect(Collectors.toList())));
			String expected = kind == FastFurnace.SMOKER ? "0:3xitem.beefRaw 1:2xitem.coal 3:3xitem.version-extra.raw_iron"
					: "0:3xitem.version-extra.raw_iron 1:2xitem.coal 3:3xitem.beefRaw";
			LOGGER.info("Shift-clicks on meat, raw iron, and coal in a {}: {}", kind, server);
			check(server.equals(expected) && client.equals(expected), "the items should be at " + expected + ", not " + server + " and, on the client, "
					+ client);
			int shown = context.computeOnClient(running -> ((ContainerFastFurnace) running.thePlayer.openContainer).getSlot(0).inventory.getField(3));
			check(shown == FastFurnace.TICKS, "the client should know how long it takes, not " + shown);
			context.runOnClient(running -> running.thePlayer.closeScreen());
			TestWorld.waitForAnswer(context, 2);
			check(context.<Boolean>computeOnServer(running -> player(running).openContainer instanceof ContainerPlayer), "the window should be closed");
		}
	}

	private static String contents(final List<ItemStack> stacks) {
		List<String> contents = new ArrayList<>();
		for (int slot = 0; slot < stacks.size(); slot++) {
			ItemStack stack = stacks.get(slot);
			if (stack != null) {
				contents.add(slot + ":" + stack.stackSize + "x" + stack.getUnlocalizedName());
			}
		}
		return String.join(" ", contents);
	}

	/** Burning ones smoke and can be heard, others do not. */
	private static void checkLooks(final ClientGameTestContext context) {
		for (FastFurnace kind : FastFurnace.values()) {
			for (boolean isLit : new boolean[] {false, true}) {
				IBlockState state = block(kind).getDefaultState().withProperty(BlockFastFurnace.LIT, isLit);
				PlayedSounds.take(context);
				int particles = context.computeOnClient(client -> {
					client.effectRenderer.clearEffects(client.theWorld);
					Random random = new Random(1);
					for (int tick = 0; tick < 60; tick++) {
						block(kind).randomDisplayTick(client.theWorld, PLACE, state, random);
					}
					return Integer.parseInt(client.effectRenderer.getStatistics());
				});
				String heard = PlayedSounds.takeNames(context, "block.");
				String sound = kind == FastFurnace.SMOKER ? "smoker.smoke" : "blastfurnace.fire_crackle";
				LOGGER.info("A {} in 60 random ticks while {}: {} particles, \"{}\"", kind, isLit ? "lit" : "out", particles, heard);
				check(particles == (isLit ? 60 : 0) && heard.contains(sound) == isLit && heard.replace(sound, "").trim().isEmpty(),
						"only a burning one should smoke and crackle, but there were " + particles + " particles and \"" + heard + "\"");
			}
		}
		context.runOnServer(server -> world(server).setBlockToAir(PLACE));
	}
}
