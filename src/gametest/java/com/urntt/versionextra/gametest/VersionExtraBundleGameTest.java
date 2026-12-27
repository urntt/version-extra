package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.bundle.BundleChoice;
import com.urntt.versionextra.bundle.BundleContents;
import com.urntt.versionextra.item.ExtraItems;
import java.util.Arrays;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Slot;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.input.Mouse;

/** Checks bundles: what goes in, the clicks and the wheel, dropping what is in them, and how they look. */
final class VersionExtraBundleGameTest implements ClientGameTest {
	/** Slots of the player's inventory: the result of the four crafting slots, the first of these, and the hotbar. */
	private static final int RESULT = 0;
	private static final int GRID = 1;
	private static final int HOTBAR = 36;
	private static final int FREE = 44;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraBundleGameTest::checkRecipes);
		context.runOnServer(VersionExtraBundleGameTest::checkDestroyed);
		checkClicks(context);
		checkCraftingWindow(context);
		checkWheel(context);
		checkLooks(context);
		context.runOnServer(VersionExtraBundleGameTest::checkPace);
		checkDropping(context);
		context.leaveWorld();
	}

	private static ItemStack bundle(final EnumDyeColor color, final ItemStack... stacks) {
		ItemStack bundle = new ItemStack(ExtraItems.bundle(color));
		if (stacks.length > 0) {
			NBTTagList items = new NBTTagList();
			Arrays.stream(stacks).forEach(stack -> items.appendTag(stack.writeToNBT(new NBTTagCompound())));
			bundle.setTagInfo("Items", items);
		}
		return bundle;
	}

	private static void checkRecipes(final MinecraftServer server) {
		checkMade(craft(server, new ItemStack(Items.string), null, null, new ItemStack(Items.leather)), ExtraItems.bundle(null), 1);
		ItemStack full = bundle(null, new ItemStack(Items.apple, 3));
		for (EnumDyeColor color : EnumDyeColor.values()) {
			ItemStack dyed = craft(server, null, new ItemStack(Items.dye, 1, color.getDyeDamage()), null, null, full);
			checkMade(dyed, ExtraItems.bundle(color), 1);
			check(describe(dyed).equals("apple*3"), "a dyed bundle should keep the apples, not " + describe(dyed));
			check(craft(server, dyed, new ItemStack(Items.dye, 1, color.getDyeDamage())) == null, "a second dye of the same color should do nothing");
		}
		check(full.getMaxStackSize() == 1, "bundles should not stack");
		check(craft(server, full, full, new ItemStack(Items.dye)) == null && craft(server, full, new ItemStack(Items.dye), new ItemStack(Items.dye)) == null,
				"only one bundle and one dye should be dyed");
	}

	/** What is in a burning bundle or shulker box falls out, but not if someone picks it up. */
	private static void checkDestroyed(final MinecraftServer server) {
		World world = world(server);
		ItemStack box = new ItemStack(ExtraBlocks.shulkerBox(null));
		NBTTagCompound tag = new NBTTagCompound();
		tag.setTag("Items", bundle(null, new ItemStack(Blocks.dirt, 9)).getTagCompound().getTag("Items"));
		box.setTagInfo("BlockEntityTag", tag);
		for (ItemStack stack : new ItemStack[] {bundle(EnumDyeColor.RED, new ItemStack(Items.apple, 3), new ItemStack(Items.iron_sword)), box}) {
			EntityItem item = new EntityItem(world, 0.5, 6.0, 0.5, stack);
			world.spawnEntityInWorld(item);
			item.attackEntityFrom(DamageSource.inFire, 1.0F);
			check(dropped(world).equals(name(stack)), "nothing should fall out of what is still there, but there is " + dropped(world));
			item.attackEntityFrom(DamageSource.inFire, 9.0F);
			item.attackEntityFrom(DamageSource.inFire, 9.0F);
			String fallen = dropped(world);
			LOGGER.info("Out of a burnt {} fell {}", stack.getItem().getUnlocalizedName(), fallen);
			check(fallen.equals(stack == box ? "dirt*9" : "apple*3 iron_sword"), "what was in it should fall out once, not " + fallen);
			clearItems(world);
		}
	}

	private static void clearItems(final World world) {
		world.loadedEntityList.stream().filter(EntityItem.class::isInstance).forEach(entity -> entity.setDead());
	}

	private static String dropped(final World world) {
		return world.loadedEntityList.stream().filter(entity -> entity instanceof EntityItem && !entity.isDead)
				.map(item -> name(((EntityItem) item).getEntityItem())).collect(Collectors.joining(" "));
	}

	private static String name(final ItemStack stack) {
		return stack == null ? "-" : Item.itemRegistry.getNameForObject(stack.getItem()).getResourcePath() + (stack.stackSize == 1 ? "" : "*" + stack.stackSize);
	}

	/** What is in it, the last one first. */
	private static String describe(final ItemStack bundle) {
		List<ItemStack> stacks = BundleContents.of(bundle).stacks();
		return stacks.isEmpty() ? "nothing" : stacks.stream().map(VersionExtraBundleGameTest::name).collect(Collectors.joining(","));
	}

	private static String describe(final EntityPlayer player) {
		StringBuilder text = new StringBuilder("mouse ").append(full(player.inventory.getItemStack()));
		for (Slot slot : player.openContainer.inventorySlots) {
			if (slot.getHasStack()) {
				text.append(", ").append(slot.slotNumber).append(' ').append(full(slot.getStack()));
			}
		}
		return text.toString();
	}

	private static String full(final ItemStack stack) {
		return stack != null && stack.getItem() == ExtraItems.bundle(null) ? "bundle(" + describe(stack) + ")" : name(stack);
	}

	/** What is where, which both sides have to agree about. */
	private static String state(final ClientGameTestContext context) {
		TestWorld.waitForAnswer(context, 2);
		String server = context.computeOnServer(running -> describe(player(running)));
		String client = context.computeOnClient(running -> describe(running.thePlayer));
		check(server.equals(client), "the client should not have " + client + ", but " + server);
		return server;
	}

	private static void click(final ClientGameTestContext context, final int slot, final int button) {
		context.runOnClient(client -> client.playerController.windowClick(client.thePlayer.openContainer.windowId, slot, button, 0, client.thePlayer));
	}

	/** What the mouse sends when it is pressed over one free slot and let go there. */
	private static void drag(final ClientGameTestContext context, final int slot, final int button) {
		context.runOnClient(client -> {
			int window = client.thePlayer.openContainer.windowId;
			client.playerController.windowClick(window, -999, button << 2, 5, client.thePlayer);
			client.playerController.windowClick(window, slot, button << 2 | 1, 5, client.thePlayer);
			client.playerController.windowClick(window, -999, button << 2 | 2, 5, client.thePlayer);
		});
	}

	private static void checkState(final ClientGameTestContext context, final String what, final String expected, final String expectedSounds) {
		String state = state(context);
		String sounds = PlayedSounds.takeNames(context, "item.bundle.");
		LOGGER.info("{}: {}, sounds \"{}\"", what, state, sounds);
		check(state.equals(expected), what + " should lead to " + expected + ", not " + state);
		check(sounds.equals(expectedSounds), what + " should sound like \"" + expectedSounds + "\", not \"" + sounds + "\"");
	}

	private static void openInventory(final ClientGameTestContext context, final ItemStack... hotbar) {
		context.runOnServer(server -> {
			player(server).inventory.clear();
			System.arraycopy(hotbar, 0, player(server).inventory.mainInventory, 0, hotbar.length);
		});
		TestWorld.waitForAnswer(context, 2);
		context.setScreen(() -> new GuiInventory(Minecraft.getMinecraft().thePlayer));
		PlayedSounds.take(context);
	}

	private static void closeInventory(final ClientGameTestContext context) {
		context.runOnClient(client -> client.thePlayer.closeScreen());
		TestWorld.waitForAnswer(context, 2);
		context.runOnServer(server -> clearItems(world(server)));
	}

	private static void checkClicks(final ClientGameTestContext context) {
		openInventory(context, bundle(null), new ItemStack(Blocks.dirt, 40), new ItemStack(Items.ender_pearl, 4), new ItemStack(Blocks.stone, 20),
				new ItemStack(ExtraBlocks.shulkerBox(null)), new ItemStack(Items.iron_sword));
		String rest = ", 40 shulker_box, 41 iron_sword";
		click(context, HOTBAR, 0);
		checkState(context, "Picking up a bundle", "mouse bundle(nothing), 37 dirt*40, 38 ender_pearl*4, 39 stone*20" + rest, "");
		click(context, HOTBAR + 1, 0);
		checkState(context, "A click with it on dirt", "mouse bundle(dirt*40), 38 ender_pearl*4, 39 stone*20" + rest, "insert");
		// 40/64 + 4/16 leave room for 8/64.
		click(context, HOTBAR + 2, 0);
		checkState(context, "One on pearls", "mouse bundle(ender_pearl*4,dirt*40), 39 stone*20" + rest, "insert");
		click(context, HOTBAR + 3, 0);
		checkState(context, "One on more stone than fits", "mouse bundle(stone*8,ender_pearl*4,dirt*40), 39 stone*12" + rest, "insert");
		click(context, HOTBAR + 3, 0);
		checkState(context, "One while it is full", "mouse bundle(stone*8,ender_pearl*4,dirt*40), 39 stone*12" + rest, "insert_fail");
		drag(context, FREE, 1);
		checkState(context, "A right click on a free slot, which counts as a drag", "mouse bundle(ender_pearl*4,dirt*40), 39 stone*12" + rest + ", 44 stone*8", "remove_one");
		click(context, HOTBAR + 4, 0);
		checkState(context, "A click on a shulker box", "mouse bundle(ender_pearl*4,dirt*40), 39 stone*12" + rest + ", 44 stone*8", "insert_fail");
		click(context, HOTBAR, 0);
		checkState(context, "Putting it down", "mouse -, 36 bundle(ender_pearl*4,dirt*40), 39 stone*12" + rest + ", 44 stone*8", "");
		click(context, FREE, 0);
		click(context, HOTBAR, 0);
		checkState(context, "A click on it with stone", "mouse -, 36 bundle(stone*8,ender_pearl*4,dirt*40), 39 stone*12" + rest, "insert");
		click(context, HOTBAR, 1);
		checkState(context, "A right click on it", "mouse stone*8, 36 bundle(ender_pearl*4,dirt*40), 39 stone*12" + rest, "remove_one");
		click(context, FREE, 0);
		click(context, HOTBAR + 5, 0);
		click(context, HOTBAR, 0);
		checkState(context, "A click on it with a sword", "mouse iron_sword, 36 bundle(ender_pearl*4,dirt*40), 39 stone*12, 40 shulker_box, 44 stone*8",
				"insert_fail");
		// The same items come together, and move to the front.
		context.runOnServer(server -> player(server).inventory.mainInventory[5] = new ItemStack(Blocks.dirt, 2));
		TestWorld.waitForAnswer(context, 2);
		click(context, HOTBAR + 5, 0);
		click(context, HOTBAR, 0);
		checkState(context, "A click on it with more dirt", "mouse -, 36 bundle(dirt*42,ender_pearl*4), 39 stone*12, 40 shulker_box, 41 iron_sword, 44 stone*8",
				"insert");
		closeInventory(context);

		// A bundle in another weighs a sixteenth more than what is in it.
		openInventory(context, bundle(null, new ItemStack(Blocks.stone, 56)), bundle(null, new ItemStack(Blocks.dirt, 4)), bundle(null, new ItemStack(Blocks.dirt, 5)));
		click(context, HOTBAR, 0);
		click(context, HOTBAR + 2, 0);
		check(PlayedSounds.takeNames(context, "item.bundle.").equals("insert_fail"), "a bundle with 5/64 in it should not fit where 8/64 are free");
		click(context, HOTBAR + 1, 0);
		checkState(context, "A click with a bundle on another", "mouse bundle(bundle,stone*56), 38 bundle(dirt*5)", "insert");
		click(context, HOTBAR, 0);
		closeInventory(context);
	}

	/** Of what one crafts, a bundle takes all or nothing, and what it takes out of there uses up what it is made of. */
	private static void checkCraftingWindow(final ClientGameTestContext context) {
		openInventory(context, bundle(null, new ItemStack(Blocks.stone, 61)), new ItemStack(Blocks.log, 2), bundle(null));
		click(context, HOTBAR + 1, 0);
		click(context, GRID, 0);
		click(context, HOTBAR, 0);
		click(context, RESULT, 0);
		checkState(context, "A click on four planks with room for three", "mouse bundle(stone*61), 0 planks*4, 1 log*2, 38 bundle(nothing)", "insert_fail");
		click(context, HOTBAR, 0);
		click(context, HOTBAR + 2, 0);
		click(context, RESULT, 0);
		checkState(context, "One with room for them", "mouse bundle(planks*4), 0 planks*4, 1 log, 36 bundle(stone*61)", "insert");
		click(context, HOTBAR + 2, 0);
		closeInventory(context);
	}

	private static void pointAt(final ClientGameTestContext context, final int slot) {
		int[] place = context.computeOnClient(client -> {
			GuiContainer screen = (GuiContainer) client.currentScreen;
			Slot pointedAt = client.thePlayer.openContainer.getSlot(slot);
			return new int[] {(int) Internals.get(screen, GuiContainer.class, "guiLeft") + pointedAt.xDisplayPosition + 8,
					(int) Internals.get(screen, GuiContainer.class, "guiTop") + pointedAt.yDisplayPosition + 8};
		});
		context.moveCursor(place[0], place[1]);
		context.waitForFrames(3);
	}

	/** Turns the wheel, up for a positive number, and returns whether the mod used it. */
	private static boolean turnWheel(final ClientGameTestContext context, final int steps) {
		return context.computeOnClient(client -> {
			Internals.set(null, Mouse.class, "event_dwheel", steps * 120);
			boolean isUsed = MinecraftForge.EVENT_BUS.post(new GuiScreenEvent.MouseInputEvent.Pre(client.currentScreen));
			Internals.set(null, Mouse.class, "event_dwheel", 0);
			return isUsed;
		});
	}

	private static String choices(final ClientGameTestContext context, final int slot) {
		TestWorld.waitForAnswer(context, 2);
		int client = context.computeOnClient(running -> BundleChoice.of(running.thePlayer, running.thePlayer.openContainer.getSlot(slot).getStack()));
		int server = context.computeOnServer(running -> BundleChoice.of(player(running), player(running).openContainer.getSlot(slot).getStack()));
		check(client == server, "the server should know that " + client + " is chosen, not " + server);
		return client + " ";
	}

	private static void checkWheel(final ClientGameTestContext context) {
		openInventory(context, bundle(null, new ItemStack(Items.apple), new ItemStack(Items.bread), new ItemStack(Items.cookie)), bundle(null));
		pointAt(context, FREE);
		check(!turnWheel(context, 1), "the wheel should do nothing beside a bundle");
		pointAt(context, HOTBAR + 1);
		check(!turnWheel(context, 1), "the wheel should do nothing on an empty bundle");
		pointAt(context, HOTBAR);
		StringBuilder choices = new StringBuilder(choices(context, HOTBAR));
		for (int step : new int[] {-1, -1, -1, -1, 1, 1}) {
			check(turnWheel(context, step), "the wheel should choose");
			choices.append(choices(context, HOTBAR));
		}
		LOGGER.info("The wheel chooses {}", choices);
		check(choices.toString().equals("-1 0 1 2 0 2 1 "), "the wheel should go through three stacks, not " + choices);
		context.takeScreenshot("version-extra-bundle-chosen");
		click(context, HOTBAR, 1);
		checkState(context, "A right click with the second chosen", "mouse bread, 36 bundle(apple,cookie), 37 bundle(nothing)", "remove_one");
		check(choices(context, HOTBAR).equals("-1 "), "nothing should be chosen after that");
		turnWheel(context, 1);
		check(choices(context, HOTBAR).equals("1 "), "the wheel should go up to the last one from nothing, not " + choices(context, HOTBAR));
		pointAt(context, FREE);
		check(choices(context, HOTBAR).equals("-1 "), "nothing should be chosen once the mouse is elsewhere");
		click(context, FREE, 0);

		pointAt(context, HOTBAR);
		turnWheel(context, -1);
		check(!choices(context, HOTBAR).equals("-1 "), "the wheel should choose again");
		closeInventory(context);
		TestWorld.waitForAnswer(context, 3);
		check(context.<Integer>computeOnServer(server -> BundleChoice.of(player(server), player(server).inventory.mainInventory[0])) == BundleChoice.NONE,
				"nothing should be chosen once the window is closed");
		context.moveCursor(0, 0);
	}

	private static void checkLooks(final ClientGameTestContext context) {
		ItemStack[] many = new ItemStack[14];
		Arrays.setAll(many, index -> new ItemStack(Blocks.wool, index == 13 ? 3 : 1, index));
		openInventory(context, bundle(null), bundle(EnumDyeColor.LIME, many), bundle(EnumDyeColor.BLUE, new ItemStack(Items.apple, 32), new ItemStack(Items.cookie, 31)),
				bundle(EnumDyeColor.BLACK, new ItemStack(Blocks.dirt, 64)));
		String[] expected = {"Bundle|Can hold|Empty", "Lime Bundle|+", "Blue Bundle|32|31", "Black Bundle|64|Full"};
		for (int slot = 0; slot < expected.length; slot++) {
			pointAt(context, HOTBAR + slot);
			context.takeScreenshot("version-extra-bundle-" + slot);
			String texts = drawnTooltip(context, HOTBAR + slot);
			LOGGER.info("The tooltip of bundle {}: {}", slot, texts);
			for (String part : expected[slot].split("\\|")) {
				check(texts.contains(part), "the tooltip should have \"" + part + "\", but is " + texts);
			}
		}
		pointAt(context, HOTBAR + 1);
		// Of more than twelve stacks, eleven are shown at most, and two fewer if the last row of four has two places left.
		String count = drawnTooltip(context, HOTBAR + 1);
		check(count.contains("+7"), "the seven items of five hidden stacks should be counted, not as in " + count);
		// The bar below the icon: how long and in which color.
		String bars = context.computeOnClient(client -> Arrays.stream(client.thePlayer.inventory.mainInventory, 0, 4)
				.map(stack -> bar(client.getRenderItem(), stack)).collect(Collectors.joining(" ")));
		LOGGER.info("The bars of the bundles: {}", bars);
		check(bars.equals("- 4 7087FF 12 7087FF 13 FF5454"), "the bars should show how full the bundles are, not " + bars);
		closeInventory(context);
		context.moveCursor(0, 0);
	}

	/** How wide the colored line is that is drawn over an icon, and its color. */
	private static String bar(final RenderItem renderer, final ItemStack stack) {
		List<DrawnVertices.Batch> drawn = DrawnVertices.batches(() -> renderer.renderItemOverlayIntoGUI(Minecraft.getMinecraft().fontRendererObj, stack, 0, 0,
				null));
		if (drawn.isEmpty()) {
			return "-";
		}
		DrawnVertices.Batch last = drawn.get(drawn.size() - 1);
		DoubleSummaryStatistics width = last.vertices.stream().mapToDouble(vertex -> vertex.x).summaryStatistics();
		return String.format("%.0f %02X%02X%02X", width.getMax() - width.getMin(), Math.round(last.state.color[0] * 255.0F),
				Math.round(last.state.color[1] * 255.0F), Math.round(last.state.color[2] * 255.0F));
	}

	private static String drawnTooltip(final ClientGameTestContext context, final int slot) {
		return context.computeOnClient(client -> {
			GuiContainer screen = (GuiContainer) client.currentScreen;
			Slot pointedAt = client.thePlayer.openContainer.getSlot(slot);
			int x = (int) Internals.get(screen, GuiContainer.class, "guiLeft") + pointedAt.xDisplayPosition + 8;
			int y = (int) Internals.get(screen, GuiContainer.class, "guiTop") + pointedAt.yDisplayPosition + 8;
			return DrawnTexts.of(() -> screen.drawScreen(x, y, 0.0F)).toString();
		});
	}

	/** The second stack takes some time, so that a short click only drops one. */
	private static void checkPace(final MinecraftServer server) {
		ItemStack bundle = bundle(null, new ItemStack(Items.apple), new ItemStack(Items.bread), new ItemStack(Items.cookie), new ItemStack(Items.iron_sword),
				new ItemStack(Items.stick));
		StringBuilder ticks = new StringBuilder();
		for (int left = 200; left > 175; left--) {
			String before = describe(bundle);
			ExtraItems.bundle(null).onUsingTick(bundle, player(server), left);
			ticks.append(before.equals(describe(bundle)) ? "" : left + " ");
		}
		LOGGER.info("With how many ticks left of 200 a bundle drops something: {}", ticks);
		check(ticks.toString().equals("200 188 186 184 182 "), "it should drop them at other times than at " + ticks);
		clearItems(world(server));
	}

	/** While the use key is held, the stacks fall out one after the other, the last one first. */
	private static void checkDropping(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			player(server).inventory.clear();
			player(server).inventory.mainInventory[player(server).inventory.currentItem] = bundle(null, new ItemStack(Items.apple, 2), new ItemStack(Items.bread),
					new ItemStack(Items.cookie, 5), new ItemStack(Items.iron_sword));
			clearItems(world(server));
		});
		TestWorld.waitForAnswer(context, 3);
		PlayedSounds.take(context);
		context.holdKey(settings -> settings.keyBindUseItem);
		StringBuilder log = new StringBuilder();
		String before = "";
		for (String contents : TickLog.of(context, 30, server -> { }, server -> describe(player(server).inventory.getCurrentItem()))) {
			if (!contents.equals(before)) {
				log.append(contents).append(' ');
				before = contents;
			}
		}
		boolean isSwinging = context.computeOnClient(client -> client.thePlayer.isSwingInProgress);
		context.releaseKey(settings -> settings.keyBindUseItem);
		TestWorld.waitForAnswer(context, 3);
		String dropped = context.computeOnServer(server -> dropped(world(server)));
		String sounds = PlayedSounds.takeNames(context, "item.bundle.");
		LOGGER.info("A bundle that is used holds one after the other {}, drops {}, and sounds like {}", log, dropped, sounds);
		check(log.toString().endsWith("bread,cookie*5,iron_sword cookie*5,iron_sword iron_sword nothing "), "one stack after the other should fall out, not as in " + log);
		check(dropped.equals("apple*2 bread cookie*5 iron_sword"), "all four should be on the ground, not " + dropped);
		check(sounds.split(" ").length == 8 && sounds.contains("drop_contents") && sounds.contains("remove_one"), "each should be heard falling, not as " + sounds);
		context.runOnServer(server -> {
			clearItems(world(server));
			player(server).inventory.clear();
		});
	}
}
