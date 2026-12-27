package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.client.gui.StonecutterScreen;
import com.urntt.versionextra.stonecutter.BlockStonecutter;
import com.urntt.versionextra.stonecutter.ContainerStonecutter;
import com.urntt.versionextra.stonecutter.Stonecutting;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ContainerPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Checks the stonecutter: how it stands, what it makes of each block, and its window. */
final class VersionExtraStonecutterGameTest implements ClientGameTest {
	private static final BlockPos PLACE = new BlockPos(0, 4, 3);
	private static final int FIRST_HOTBAR_SLOT = 29;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraStonecutterGameTest::checkBlock);
		context.runOnServer(VersionExtraStonecutterGameTest::checkCuts);
		checkWindow(context);
		checkFullInventory(context);
		context.leaveWorld();
	}

	private static void checkBlock(final MinecraftServer server) {
		ItemStack stone = new ItemStack(Blocks.stone);
		checkMade(craft(server, null, new ItemStack(Items.iron_ingot), null, stone, stone, stone), Item.getItemFromBlock(ExtraBlocks.STONECUTTER), 1);
		World world = world(server);
		EntityPlayerMP player = player(server);
		StringBuilder facings = new StringBuilder();
		for (int yaw = 0; yaw < 360; yaw += 90) {
			player.rotationYaw = yaw;
			ItemStack stack = new ItemStack(ExtraBlocks.STONECUTTER);
			player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
			check(stack.onItemUse(player, world, PLACE.down(), EnumFacing.UP, 0.5F, 1.0F, 0.5F), "the stonecutter should be placed");
			IBlockState state = world.getBlockState(PLACE);
			facings.append(state.getValue(BlockStonecutter.FACING)).append(' ');
			check(ExtraBlocks.STONECUTTER.getStateFromMeta(ExtraBlocks.STONECUTTER.getMetaFromState(state)) == state, state + " should be saved");
			check(ExtraBlocks.STONECUTTER.getCollisionBoundingBox(world, PLACE, state).maxY == PLACE.getY() + 0.5625, "it should be 9 pixels high");
			world.setBlockToAir(PLACE);
		}
		player.inventory.clear();
		player.rotationYaw = 0.0F;
		check(facings.toString().equals("north east south west "), "it should face the player, not " + facings);
	}

	private static String name(final ItemStack stack) {
		return Block.blockRegistry.getNameForObject(Block.getBlockFromItem(stack.getItem())).getResourcePath()
				+ (stack.getMetadata() == 0 ? "" : ":" + stack.getMetadata()) + (stack.stackSize == 1 ? "" : "*" + stack.stackSize);
	}

	/** Of all blocks, only these can be cut, into these. */
	private static void checkCuts(final MinecraftServer server) {
		List<String> cuts = new ArrayList<>();
		for (Block block : Block.blockRegistry) {
			Item item = Item.getItemFromBlock(block);
			if (item == null) {
				continue;
			}
			List<ItemStack> kinds = new ArrayList<>();
			for (int meta = 0; meta < (item.getHasSubtypes() ? 16 : 1); meta++) {
				kinds.add(new ItemStack(item, 1, meta));
			}
			for (ItemStack kind : kinds) {
				List<ItemStack> results = Stonecutting.of(kind);
				if (!results.isEmpty()) {
					cuts.add(name(kind) + "=" + results.stream().map(VersionExtraStonecutterGameTest::name).collect(Collectors.joining(",")));
				}
			}
		}
		String all = String.join(" ", cuts);
		LOGGER.info("What can be cut: {}", all);
		check(all.equals("stone=stonebrick:3,cobblestone,stone_slab:3*2,stone_stairs,cobblestone_wall,stone_slab:5*2,stone_brick_stairs,stonebrick,"
				+ "stone_slab*2 stone:1=stone:2 stone:3=stone:4 stone:5=stone:6 cobblestone=stone_slab:3*2,stone_stairs,cobblestone_wall "
				+ "sandstone=sandstone:1,sandstone:2,stone_slab:1*2,sandstone_stairs brick_block=stone_slab:4*2,brick_stairs "
				+ "mossy_cobblestone=cobblestone_wall:1 stonebrick=stonebrick:3,stone_slab:5*2,stone_brick_stairs "
				+ "nether_brick=stone_slab:6*2,nether_brick_stairs quartz_block=quartz_block:1,quartz_block:2,stone_slab:7*2,quartz_stairs "
				+ "red_sandstone=red_sandstone:1,red_sandstone:2,stone_slab2*2,red_sandstone_stairs"), "these are not the cuts of the newer game: " + all);
		check(Stonecutting.of(null).isEmpty() && Stonecutting.of(new ItemStack(Items.apple)).isEmpty(), "an apple cannot be cut");
		check(CreativeTabs.tabDecorations == ExtraBlocks.STONECUTTER.getCreativeTabToDisplayOn(), "it should be among the decorations");
	}

	private static void open(final ClientGameTestContext context) {
		context.runOnServer(server -> world(server).setBlockState(PLACE, ExtraBlocks.STONECUTTER.getDefaultState()));
		TestWorld.waitForAnswer(context, 2);
		context.runOnClient(client -> client.playerController.onPlayerRightClick(client.thePlayer, client.theWorld, null, PLACE, EnumFacing.UP,
				new Vec3(PLACE).addVector(0.5, 0.5625, 0.5)));
		context.waitFor("the window", client -> client.currentScreen instanceof StonecutterScreen);
		TestWorld.waitForAnswer(context, 2);
	}

	/** Clicks a place of the window as the mouse does. */
	private static void clickAt(final ClientGameTestContext context, final int x, final int y) {
		context.runOnClient(client -> {
			Method click = Internals.method(StonecutterScreen.class, "mouseClicked", int.class, int.class, int.class);
			int left = (int) Internals.get(client.currentScreen, GuiContainer.class, "guiLeft");
			int top = (int) Internals.get(client.currentScreen, GuiContainer.class, "guiTop");
			Internals.call(click, client.currentScreen, left + x, top + y, 0);
		});
		TestWorld.waitForAnswer(context, 3);
	}

	private static void shiftClick(final ClientGameTestContext context, final int slot) {
		context.runOnClient(client -> client.playerController.windowClick(client.thePlayer.openContainer.windowId, slot, 0, 1, client.thePlayer));
		TestWorld.waitForAnswer(context, 3);
	}

	/** What is chosen, in the slots of the window, and in the inventory, which the client has to know as well. */
	private static String contents(final ClientGameTestContext context) {
		String server = context.computeOnServer(running -> contents((ContainerStonecutter) player(running).openContainer));
		String client = context.computeOnClient(running -> contents((ContainerStonecutter) running.thePlayer.openContainer));
		check(server.equals(client), "the client should not show " + client + " for " + server);
		return server;
	}

	private static String contents(final ContainerStonecutter window) {
		StringBuilder contents = new StringBuilder().append(window.choice()).append(" of ").append(window.results().size());
		for (int slot = 0; slot < window.inventorySlots.size(); slot++) {
			ItemStack stack = window.getSlot(slot).getStack();
			if (stack != null) {
				contents.append(' ').append(slot).append(':').append(name(stack));
			}
		}
		return contents.toString();
	}

	private static void checkWindow(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			player(server).inventory.clear();
			player(server).inventory.mainInventory[0] = new ItemStack(Blocks.stone, 5);
			player(server).inventory.mainInventory[1] = new ItemStack(Blocks.dirt, 5);
		});
		open(context);
		String texts = context.computeOnClient(client -> DrawnTexts.of(() -> client.currentScreen.drawScreen(0, 0, 0.0F))).toString();
		check(texts.contains("Stonecutter") && texts.contains("Inventory"), "the window should have its titles, not " + texts);
		shiftClick(context, FIRST_HOTBAR_SLOT + 1);
		shiftClick(context, FIRST_HOTBAR_SLOT);
		String filled = contents(context);
		// The third button of the first row are slabs of cobblestone, the second of the third row does not exist.
		PlayedSounds.take(context);
		clickAt(context, 52 + 2 * 16 + 8, 15 + 9);
		String chosen = contents(context);
		clickAt(context, 52 + 16 + 8, 15 + 2 * 18 + 9);
		check(contents(context).equals(chosen), "a click beside the buttons should change nothing");
		String clicked = PlayedSounds.takeNames(context, "ui.");
		context.moveCursor(0, 0);
		context.takeScreenshot("version-extra-stonecutter");
		LOGGER.info("A stonecutter after shift-clicks on dirt and stone: {}, and after a click on the third button: {}", filled, chosen);
		check(filled.equals("-1 of 9 0:stone*5 2:dirt*5"), "the stone should go in, and dirt should not, but there is " + filled);
		check(chosen.equals("2 of 9 0:stone*5 1:stone_slab:3*2 2:dirt*5"), "slabs should be chosen, not " + chosen);
		check(clicked.equals("stonecutter.select_recipe"), "a click should be heard, not \"" + clicked + "\"");
		String tooltip = tooltip(context, 52 + 2 * 16 + 8, 15 + 9);
		check(tooltip.contains("Cobblestone Slab") && !tooltip(context, 10, 10).contains("Cobblestone Slab"), "the button should have a tooltip, not " + tooltip);

		// One is taken with the mouse, the rest with a shift-click.
		context.runOnClient(client -> client.playerController.windowClick(client.thePlayer.openContainer.windowId, 1, 0, 0, client.thePlayer));
		TestWorld.waitForAnswer(context, 3);
		String taken = contents(context);
		check(context.<String>computeOnServer(server -> name(player(server).inventory.getItemStack())).equals("stone_slab:3*2"), "two slabs should be on the "
				+ "mouse");
		String cut = PlayedSounds.takeNames(context, "ui.");
		context.runOnClient(client -> client.playerController.windowClick(client.thePlayer.openContainer.windowId, 3, 0, 0, client.thePlayer));
		shiftClick(context, 1);
		String all = contents(context);
		String cutAll = PlayedSounds.takeNames(context, "ui.");
		LOGGER.info("After taking one: {}, after a shift-click: {}, which sound like {} and {}", taken, all, cut, cutAll);
		check(taken.equals("2 of 9 0:stone*4 1:stone_slab:3*2 2:dirt*5"), "one stone should be used, not " + taken);
		check(cut.equals("stonecutter.take_result") && cutAll.equals(cut), "taking one or all should be heard once, not as \"" + cut + "\" and \"" + cutAll + "\"");
		check(all.equals("-1 of 0 2:dirt*5 3:stone_slab:3*10"), "a shift-click should cut all of it, not " + all);

		// Something else in it takes the choice back, and closing gives it back.
		context.runOnServer(server -> player(server).inventory.mainInventory[0] = new ItemStack(Blocks.sandstone, 3));
		TestWorld.waitForAnswer(context, 2);
		shiftClick(context, FIRST_HOTBAR_SLOT);
		check(contents(context).startsWith("-1 of 4 0:sandstone*3 2:"), "nothing should be chosen for another block, not " + contents(context));
		context.runOnClient(client -> client.thePlayer.closeScreen());
		TestWorld.waitForAnswer(context, 2);
		check(context.<Boolean>computeOnServer(server -> player(server).openContainer instanceof ContainerPlayer
				&& player(server).inventory.hasItem(Item.getItemFromBlock(Blocks.sandstone))), "the sandstone should be back in the inventory");
	}

	private static String tooltip(final ClientGameTestContext context, final int x, final int y) {
		return context.computeOnClient(client -> {
			GuiScreen screen = client.currentScreen;
			int left = (int) Internals.get(screen, GuiContainer.class, "guiLeft");
			int top = (int) Internals.get(screen, GuiContainer.class, "guiTop");
			return DrawnTexts.of(() -> screen.drawScreen(left + x, top + y, 0.0F)).toString();
		});
	}

	/** Of two slabs for which there is only room for one, the other one falls down and is not lost. */
	private static void checkFullInventory(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			for (int slot = 0; slot < player(server).inventory.mainInventory.length; slot++) {
				player(server).inventory.mainInventory[slot] = new ItemStack(Blocks.dirt, 64);
			}
			player(server).inventory.mainInventory[0] = new ItemStack(Blocks.stone_slab, 63, 3);
		});
		open(context);
		context.runOnServer(server -> player(server).openContainer.getSlot(0).putStack(new ItemStack(Blocks.cobblestone, 2)));
		TestWorld.waitForAnswer(context, 2);
		clickAt(context, 52 + 8, 15 + 9);
		shiftClick(context, 1);
		int slabs = context.computeOnServer(server -> world(server).loadedEntityList.stream().filter(EntityItem.class::isInstance)
				.map(item -> ((EntityItem) item).getEntityItem()).filter(stack -> name(stack).startsWith("stone_slab:3")).mapToInt(stack -> stack.stackSize).sum());
		String left = context.computeOnServer(server -> name(player(server).openContainer.getSlot(0).getStack()) + " "
				+ name(player(server).inventory.mainInventory[0]));
		LOGGER.info("With room for one slab, a shift-click leaves {} and drops {}", left, slabs);
		check(left.equals("cobblestone stone_slab:3*64") && slabs == 1, "the slab without room should be dropped, but there are " + left + " and " + slabs);
		context.runOnClient(client -> client.thePlayer.closeScreen());
		context.runOnServer(server -> player(server).inventory.clear());
	}
}
