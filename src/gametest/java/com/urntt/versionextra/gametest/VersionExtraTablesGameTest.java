package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.client.gui.GrindstoneScreen;
import com.urntt.versionextra.client.gui.SmithingScreen;
import com.urntt.versionextra.grindstone.AttachFace;
import com.urntt.versionextra.grindstone.BlockGrindstone;
import com.urntt.versionextra.grindstone.GrindstoneShape;
import com.urntt.versionextra.gui.TableContainer;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.trim.ArmorTrim;
import com.urntt.versionextra.trim.TrimMaterial;
import com.urntt.versionextra.trim.TrimPattern;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.zip.CRC32;
import net.minecraft.block.Block;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;

/** Checks the grindstone and the smithing table: how they stand, what they make, and their windows. */
final class VersionExtraTablesGameTest implements ClientGameTest {
	private static final BlockPos TABLE = new BlockPos(0, 4, 2);
	private static final double NEAR = 8.0;
	private static final int SMALL_WINDOW_SLOTS = 3;
	private static final int PIXELS = 16;
	/** The room that a grindstone takes in the newer game, as a checksum: on the floor, a wall, and the ceiling, facing south to east. */
	private static final long[][] SHAPES = {
		{0xE886CE87L, 0xF86D6CE4L, 0xE886CE87L, 0xF86D6CE4L},
		{0x8D90C3E2L, 0xA82CC6F2L, 0x14C15ACAL, 0x484CECBFL},
		{0xF7099219L, 0x58A40463L, 0xF7099219L, 0x58A40463L},
	};

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		checkShapes(context);
		checkPlacing(context);
		checkGrinding(context);
		checkGrindstoneWindow(context);
		checkSmithing(context);
		checkSmithingWindow(context);
		checkClosing(context);
		context.leaveWorld();
	}

	// The grindstone as a block

	private static void checkShapes(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			Block block = ExtraBlocks.GRINDSTONE;
			for (AttachFace face : AttachFace.values()) {
				for (EnumFacing facing : EnumFacing.HORIZONTALS) {
					IBlockState state = block.getDefaultState().withProperty(BlockGrindstone.FACE, face).withProperty(BlockGrindstone.FACING, facing);
					check(block.getStateFromMeta(block.getMetaFromState(state)) == state, state + " should be saved");
					long shape = checksum(GrindstoneShape.parts(state));
					check(shape == SHAPES[face.ordinal()][facing.getHorizontalIndex()],
							"the shape of " + state + " should be the newer game's, not " + Long.toHexString(shape));
				}
			}
			world(server).setBlockState(TABLE, block.getDefaultState().withProperty(BlockGrindstone.FACE, AttachFace.FLOOR));
			List<AxisAlignedBB> boxes = world(server).getCollidingBoundingBoxes(player(server),
					new AxisAlignedBB(TABLE.getX() + 0.1, TABLE.getY() + 0.1, TABLE.getZ() + 0.1, TABLE.getX() + 0.9, TABLE.getY() + 0.9, TABLE.getZ() + 0.9));
			check(boxes.size() == 5, "one should bump into the wheel, the legs, and the pivots, not " + boxes);
			// Beside the wheel and above the legs, one looks past it.
			double x = TABLE.getX() + 3.0 / 16.0;
			double y = TABLE.getY() + 15.0 / 16.0;
			check(world(server).rayTraceBlocks(new Vec3(x, y, 0.0), new Vec3(x, y, 4.0)) == null, "nothing should be beside the wheel");
			check(world(server).rayTraceBlocks(new Vec3(x + 0.25, y, 0.0), new Vec3(x + 0.25, y, 4.0)) != null, "the wheel should be there");
			world(server).setBlockToAir(TABLE);
		});
	}

	/** Which of a block's 4096 small cubes the boxes fill. */
	private static long checksum(final List<AxisAlignedBB> boxes) {
		byte[] filled = new byte[PIXELS * PIXELS * PIXELS];
		for (AxisAlignedBB box : boxes) {
			for (int cube = 0; cube < filled.length; cube++) {
				Vec3 middle = new Vec3((cube / PIXELS / PIXELS + 0.5) / PIXELS, (cube / PIXELS % PIXELS + 0.5) / PIXELS, (cube % PIXELS + 0.5) / PIXELS);
				if (box.isVecInside(middle)) {
					filled[cube] = 1;
				}
			}
		}
		CRC32 checksum = new CRC32();
		checksum.update(filled, 0, filled.length);
		return checksum.getValue();
	}

	private static void checkPlacing(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			BlockPos stone = new BlockPos(3, 6, 3);
			world(server).setBlockState(stone, Blocks.stone.getDefaultState());
			player(server).rotationYaw = 90.0F;
			for (EnumFacing side : EnumFacing.VALUES) {
				String expected = side == EnumFacing.UP ? "floor west" : side == EnumFacing.DOWN ? "ceiling west" : "wall " + side;
				String placed = place(server.worldServerForDimension(0), player(server), stone, side, stone.offset(side));
				check(placed.equals(expected), "a click on the side " + side + " should place it as " + expected + ", not " + placed);
			}
			// In the place of a plant, it takes the block that the player looks at.
			BlockPos grass = new BlockPos(3, 4, 5);
			world(server).setBlockState(grass, Blocks.tallgrass.getDefaultState().withProperty(BlockTallGrass.TYPE, BlockTallGrass.EnumType.GRASS));
			player(server).rotationPitch = 0.0F;
			String placed = place(world(server), player(server), grass, EnumFacing.UP, grass);
			check(placed.equals("wall east"), "in the place of grass, it should stick to where the player looks, not be " + placed);
			world(server).setBlockToAir(stone);
			player(server).rotationYaw = 0.0F;
		});
	}

	private static String place(final WorldServer world, final EntityPlayerMP player, final BlockPos clicked, final EnumFacing side,
			final BlockPos expected) {
		new ItemStack(ExtraBlocks.GRINDSTONE).onItemUse(player, world, clicked, side, 0.5F, 0.5F, 0.5F);
		IBlockState state = world.getBlockState(expected);
		world.setBlockToAir(expected);
		return state.getBlock() != ExtraBlocks.GRINDSTONE ? "nowhere"
				: state.getValue(BlockGrindstone.FACE).getName() + " " + state.getValue(BlockGrindstone.FACING);
	}

	// What it makes

	private static void checkGrinding(final ClientGameTestContext context) {
		open(context, ExtraBlocks.GRINDSTONE, GrindstoneScreen.class);
		// Two items become one that lasts 5 % longer than both together.
		check(make(context, sword(200), sword(220)).equals("1xitem.swordIron@158"), "two worn swords should become one");
		check(make(context, sword(1), sword(0)).equals("1xitem.swordIron@0"), "a sword should not get better than new");
		check(make(context, sword(10), null).equals("-"), "a single worn sword should give nothing");
		check(make(context, sword(10), new ItemStack(Items.golden_sword, 1, 3)).equals("-"), "different items should give nothing");
		check(make(context, sword(10, Enchantment.sharpness, 3), null).equals("1xitem.swordIron@10"), "the enchantments should be gone");
		check(make(context, null, sword(10, Enchantment.sharpness, 3)).equals("1xitem.swordIron@10"), "also from the second slot");
		check(make(context, sword(240, Enchantment.sharpness, 3), sword(240, Enchantment.fireAspect, 1)).equals("1xitem.swordIron@218"),
				"two enchanted swords should become one without enchantments");
		ItemStack book = new ItemStack(Items.enchanted_book);
		((ItemEnchantedBook) Items.enchanted_book).addEnchantment(book, new EnchantmentData(Enchantment.efficiency, 4));
		check(make(context, book, null).equals("1xitem.book@0"), "an enchanted book should become a book");
		// The name stays, the anvil's costs do not.
		ItemStack named = sword(10, Enchantment.sharpness, 3);
		named.setStackDisplayName("Mine");
		named.setRepairCost(7);
		check(make(context, named, null).equals("1xMine@10"), "the name should stay");
		check(context.computeOnServer(server -> result(player(server)).getRepairCost() == 0), "an anvil should forget what it did");
		check(context.computeOnServer(server -> !window(player(server)).getSlot(0).isItemValid(new ItemStack(Items.stick))
				&& window(player(server)).getSlot(0).isItemValid(new ItemStack(Items.shears))), "only what wears or is enchanted should go in");
		fill(context, null, null);
	}

	private static ItemStack sword(final int damage) {
		return new ItemStack(Items.iron_sword, 1, damage);
	}

	private static ItemStack sword(final int damage, final Enchantment enchantment, final int level) {
		ItemStack sword = sword(damage);
		sword.addEnchantment(enchantment, level);
		return sword;
	}

	/** What comes out of the given items, as its number, its name, and how worn it is. */
	private static String make(final ClientGameTestContext context, final ItemStack... stacks) {
		fill(context, stacks);
		return context.computeOnServer(server -> describe(result(player(server))));
	}

	private static String describe(final ItemStack stack) {
		return stack == null ? "-" : stack.stackSize + "x" + (stack.hasDisplayName() ? stack.getDisplayName() : stack.getUnlocalizedName()) + "@"
				+ stack.getItemDamage();
	}

	private static TableContainer window(final EntityPlayerMP player) {
		return (TableContainer) player.openContainer;
	}

	static ItemStack result(final EntityPlayerMP player) {
		return window(player).resultSlot().getStack();
	}

	/** Puts the items into the open table, and waits until the client knows. */
	static void fill(final ClientGameTestContext context, final ItemStack... stacks) {
		context.runOnServer(server -> {
			for (int slot = 0; slot < stacks.length; slot++) {
				window(player(server)).getSlot(slot).putStack(stacks[slot]);
			}
		});
		TestWorld.waitForAnswer(context, 2);
	}

	/** Puts the block in front of the player, and clicks on it. */
	static void open(final ClientGameTestContext context, final Block block, final Class<? extends GuiScreen> screen) {
		IBlockState state = block == ExtraBlocks.GRINDSTONE
				? block.getDefaultState().withProperty(BlockGrindstone.FACE, AttachFace.FLOOR) : block.getDefaultState();
		context.runOnServer(server -> world(server).setBlockState(TABLE, state));
		context.waitFor("the table", client -> client.theWorld.getBlockState(TABLE) == state);
		context.runOnClient(client -> client.playerController.onPlayerRightClick(client.thePlayer, client.theWorld, null, TABLE, EnumFacing.UP,
				new Vec3(TABLE).addVector(0.5, 1.0, 0.5)));
		context.waitFor("the screen of the table", client -> screen.isInstance(client.currentScreen));
		TestWorld.waitForAnswer(context, 2);
	}

	private static void checkGrindstoneWindow(final ClientGameTestContext context) {
		context.moveCursor(0, 0);
		check(!isCrossedOut(context, "grindstone"), "an empty grindstone should not cross out the arrow");
		fill(context, sword(10), null);
		check(isCrossedOut(context, "grindstone"), "a single worn sword should cross it out");
		fill(context, sword(10, Enchantment.sharpness, 3), null);
		check(!isCrossedOut(context, "grindstone"), "an enchanted one should not");
		context.takeScreenshot("version-extra-grindstone");
		String texts = texts(context);
		check(texts.contains("Repair & Disenchant") && texts.contains("Inventory"), "the window should have its titles, not " + texts);
		// Sharpness III needs 23 levels, Fire Aspect I 10: that gives back between 17 and 33.
		fill(context, sword(10, Enchantment.sharpness, 3), sword(20, Enchantment.fireAspect, 1));
		PlayedSounds.take(context);
		context.runOnServer(server -> player(server).experienceTotal = 0);
		click(context, 2, 0, 1);
		check(context.computeOnServer(server -> window(player(server)).getSlot(0).getStack() == null && window(player(server)).getSlot(1).getStack() == null
				&& result(player(server)) == null), "what went in should be used up");
		check(context.computeOnServer(server -> player(server).inventory.getStackInSlot(8) != null
				&& player(server).inventory.getStackInSlot(8).getItem() == Items.iron_sword), "a shift-click should take the sword to the end of the hotbar");
		String sounds = PlayedSounds.takeNames(context, "block.");
		check(sounds.equals("grindstone.use"), "taking it should be heard once, not as \"" + sounds + "\"");
		int experience = context.computeOnServer(server -> player(server).experienceTotal
				+ world(server).getEntitiesWithinAABB(EntityXPOrb.class, around(TABLE)).stream().mapToInt(EntityXPOrb::getXpValue).sum());
		LOGGER.info("The grindstone gave {} experience", experience);
		check(experience >= 17 && experience <= 33, "it should give back 17 to 33 experience, not " + experience);
		// A shift-click puts items in, and takes them out again.
		context.runOnServer(server -> player(server).inventory.mainInventory[8] = null);
		give(context, sword(10));
		click(context, SMALL_WINDOW_SLOTS + 27, 0, 1);
		check(context.computeOnServer(server -> describe(window(player(server)).getSlot(0).getStack())).equals("1xitem.swordIron@10"),
				"a shift-click should put a sword in");
		click(context, 0, 0, 1);
		check(context.computeOnServer(server -> window(player(server)).getSlot(0).getStack() == null), "and out");
		give(context, new ItemStack(Items.stick, 5));
		click(context, SMALL_WINDOW_SLOTS + 27, 0, 1);
		check(context.computeOnServer(server -> window(player(server)).getSlot(0).getStack() == null), "but not sticks");
		context.runOnServer(server -> player(server).inventory.clear());
		close(context);
	}

	private static AxisAlignedBB around(final BlockPos pos) {
		return new AxisAlignedBB(pos, pos.add(1, 1, 1)).expand(NEAR, NEAR, NEAR);
	}

	/** Puts {@code stack} into the first slot of the hotbar. */
	private static void give(final ClientGameTestContext context, final ItemStack stack) {
		context.runOnServer(server -> player(server).inventory.mainInventory[0] = stack);
		TestWorld.waitForAnswer(context, 2);
	}

	private static void click(final ClientGameTestContext context, final int slot, final int button, final int mode) {
		context.runOnClient(client -> client.playerController.windowClick(client.thePlayer.openContainer.windowId, slot, button, mode, client.thePlayer));
		TestWorld.waitForAnswer(context, 3);
	}

	static void close(final ClientGameTestContext context) {
		context.runOnClient(client -> client.thePlayer.closeScreen());
		TestWorld.waitForAnswer(context, 3);
	}

	/** Whether the open screen draws the crossed out arrow. */
	private static boolean isCrossedOut(final ClientGameTestContext context, final String name) {
		return textures(context).contains("textures/gui/sprites/container/" + name + "/error.png");
	}

	/** The names of the mod's textures that the open screen draws. */
	private static List<String> textures(final ClientGameTestContext context) {
		return context.computeOnClient(client -> DrawnTextures.of(() -> client.currentScreen.drawScreen(0, 0, 0.0F)));
	}

	private static String texts(final ClientGameTestContext context) {
		return context.computeOnClient(client -> DrawnTexts.of(() -> client.currentScreen.drawScreen(0, 0, 0.0F))).toString();
	}

	// The smithing table

	private static void checkSmithing(final ClientGameTestContext context) {
		open(context, ExtraBlocks.SMITHING_TABLE, SmithingScreen.class);
		ItemStack upgrade = new ItemStack(ExtraItems.NETHERITE_UPGRADE);
		ItemStack ingot = new ItemStack(ExtraItems.NETHERITE_INGOT);
		Item[][] upgrades = {
			{Items.diamond_sword, ExtraItems.NETHERITE_SWORD}, {Items.diamond_shovel, ExtraItems.NETHERITE_SHOVEL},
			{Items.diamond_pickaxe, ExtraItems.NETHERITE_PICKAXE}, {Items.diamond_axe, ExtraItems.NETHERITE_AXE},
			{Items.diamond_hoe, ExtraItems.NETHERITE_HOE}, {Items.diamond_helmet, ExtraItems.NETHERITE_HELMET},
			{Items.diamond_chestplate, ExtraItems.NETHERITE_CHESTPLATE}, {Items.diamond_leggings, ExtraItems.NETHERITE_LEGGINGS},
			{Items.diamond_boots, ExtraItems.NETHERITE_BOOTS}, {Items.diamond_horse_armor, ExtraItems.NETHERITE_HORSE_ARMOR},
		};
		for (Item[] pair : upgrades) {
			String made = make(context, upgrade.copy(), new ItemStack(pair[0]), ingot.copy());
			check(made.equals("1x" + pair[1].getUnlocalizedName() + "@0"), pair[0].getUnlocalizedName() + " should not become " + made);
		}
		ItemStack worn = new ItemStack(Items.diamond_sword, 1, 100);
		worn.addEnchantment(Enchantment.sharpness, 5);
		worn.setStackDisplayName("Mine");
		check(make(context, upgrade.copy(), worn, ingot.copy()).equals("1xMine@100"), "the wear and the name should stay");
		check(context.computeOnServer(server -> EnchantmentHelper.getEnchantmentLevel(Enchantment.sharpness.effectId, result(player(server)))) == 5,
				"and the enchantments");
		check(make(context, upgrade.copy(), new ItemStack(Items.iron_sword), ingot.copy()).equals("-"), "iron should not become netherite");
		check(make(context, upgrade.copy(), new ItemStack(Items.diamond_sword), new ItemStack(Items.iron_ingot)).equals("-"), "nor with an iron ingot");
		ItemStack coast = new ItemStack(ExtraItems.trimTemplate(TrimPattern.COAST));
		check(make(context, coast.copy(), new ItemStack(Items.diamond_sword), ingot.copy()).equals("-"), "a sword should get no trim");
		check(make(context, coast.copy(), new ItemStack(Items.iron_helmet, 1, 7), new ItemStack(Items.dye, 1, 4)).equals("1xitem.helmetIron@7"),
				"armor should get a trim");
		check(context.computeOnServer(server -> new ArmorTrim(TrimMaterial.LAPIS, TrimPattern.COAST).equals(ArmorTrim.of(result(player(server))))
				&& result(player(server)).getTagCompound().getCompoundTag("Trim").getString("pattern").equals("minecraft:coast")), "of lapis with the coast's pattern");
		ItemStack trimmed = context.computeOnServer(server -> result(player(server)).copy());
		check(make(context, coast.copy(), trimmed, new ItemStack(Items.dye, 1, 4)).equals("-"), "the same trim again should give nothing");
		check(make(context, coast.copy(), trimmed, new ItemStack(Items.redstone)).startsWith("1x"), "but another one should");
		check(make(context, coast.copy(), new ItemStack(Items.iron_helmet), new ItemStack(Items.dye, 1, 3)).equals("-"), "other dyes should do nothing");
		fill(context, null, null, null);
	}

	private static void checkSmithingWindow(final ClientGameTestContext context) {
		context.moveCursor(0, 0);
		List<String> empty = textures(context);
		check(empty.contains("textures/gui/container/smithing.png") && empty.stream().anyMatch(name -> name.contains("slot/smithing_template"))
				&& empty.stream().noneMatch(name -> name.contains("slot/ingot") || name.contains("error")), "an empty table should show a template, not " + empty);
		ItemStack upgrade = new ItemStack(ExtraItems.NETHERITE_UPGRADE);
		fill(context, upgrade.copy(), null, null);
		List<String> icons = textures(context);
		check(icons.stream().noneMatch(name -> name.contains("slot/smithing_template")) && icons.stream().anyMatch(name -> name.contains("slot/ingot")),
				"with a template, the table should show what else goes in, not " + icons);
		check(hint(context, 1).contains("Add diamond armor, weapon, or tool") && hint(context, 2).contains("Add Netherite Ingot"), "the slots should have hints");
		fill(context, upgrade.copy(), new ItemStack(Items.iron_helmet), new ItemStack(Items.redstone));
		check(isCrossedOut(context, "smithing"), "what does not fit should cross out the arrow");
		check(standing(context) == null, "and the armor stand should wear nothing");
		fill(context, upgrade.copy(), new ItemStack(Items.diamond_chestplate), new ItemStack(ExtraItems.NETHERITE_INGOT, 3));
		check(!isCrossedOut(context, "smithing"), "what fits should not cross out the arrow");
		check(standing(context).equals("wears"), "the armor stand should wear the chestplate");
		context.takeScreenshot("version-extra-smithing");
		String title = texts(context);
		check(title.contains("Upgrade Gear"), "the window should have its title, not " + title);
		PlayedSounds.take(context);
		click(context, 3, 0, 1);
		String sounds = PlayedSounds.takeNames(context, "block.");
		check(sounds.equals("smithing_table.use"), "taking it should be heard once, not as \"" + sounds + "\"");
		check(context.computeOnServer(server -> window(player(server)).getSlot(0).getStack() == null && window(player(server)).getSlot(1).getStack() == null
				&& window(player(server)).getSlot(2).getStack().stackSize == 2), "one of each should be used up");
		fill(context, null, null, null);
		// Each item goes into the slot that it is for.
		context.runOnServer(server -> player(server).inventory.clear());
		for (ItemStack stack : new ItemStack[] {new ItemStack(ExtraItems.NETHERITE_INGOT), new ItemStack(Items.diamond_sword), upgrade.copy()}) {
			give(context, stack);
			click(context, SMALL_WINDOW_SLOTS + 1 + 27, 0, 1);
		}
		check(context.computeOnServer(server -> describe(result(player(server)))).equals("1xitem.version-extra.netherite_sword@0"),
				"shift-clicks should fill the table");
		check(standing(context).equals("holds"), "and the armor stand should hold the sword");
		fill(context, null, null, null);
	}

	/** What the armor stand in the window does with the result, or {@code null} without one. */
	private static String standing(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			client.currentScreen.drawScreen(0, 0, 0.0F);
			Object stand = Internals.get(Internals.get(client.currentScreen, SmithingScreen.class, "stand"),
					Internals.get(client.currentScreen, SmithingScreen.class, "stand").getClass(), "stand");
			if (((EntityArmorStand) stand).getHeldItem() != null) {
				return "holds";
			}
			return Arrays.stream(((EntityArmorStand) stand).getInventory()).allMatch(Objects::isNull) ? null : "wears";
		});
	}

	/** The texts while the mouse is over a slot. */
	private static String hint(final ClientGameTestContext context, final int index) {
		return context.computeOnClient(client -> {
			GuiContainer screen = (GuiContainer) client.currentScreen;
			Slot slot = screen.inventorySlots.getSlot(index);
			int left = (int) Internals.get(screen, GuiContainer.class, "guiLeft");
			int top = (int) Internals.get(screen, GuiContainer.class, "guiTop");
			// A hint may take several lines.
			return DrawnTexts.of(() -> screen.drawScreen(left + slot.xDisplayPosition + 8, top + slot.yDisplayPosition + 8, 0.0F)).stream()
					.map(line -> line.text).collect(Collectors.joining(" "));
		});
	}

	/** What is in a table goes back to the player when it closes, or to the ground. */
	private static void checkClosing(final ClientGameTestContext context) {
		context.runOnServer(server -> player(server).inventory.clear());
		fill(context, null, new ItemStack(Items.diamond_sword), new ItemStack(ExtraItems.NETHERITE_INGOT, 3));
		close(context);
		check(context.computeOnServer(server -> player(server).inventory.hasItem(Items.diamond_sword)
				&& player(server).inventory.hasItem(ExtraItems.NETHERITE_INGOT)), "the items should be back in the inventory");
		open(context, ExtraBlocks.SMITHING_TABLE, SmithingScreen.class);
		context.runOnServer(server -> {
			for (int slot = 0; slot < player(server).inventory.mainInventory.length; slot++) {
				player(server).inventory.mainInventory[slot] = new ItemStack(Items.stick, 64);
			}
		});
		fill(context, null, new ItemStack(Items.diamond_sword), null);
		// Without the table, its window closes.
		context.runOnServer(server -> world(server).setBlockToAir(TABLE));
		context.waitFor("the window to close", client -> client.currentScreen == null);
		TestWorld.waitForAnswer(context, 2);
		int dropped = context.computeOnServer(server -> world(server).getEntitiesWithinAABB(EntityItem.class, around(TABLE),
				item -> item.getEntityItem().getItem() == Items.diamond_sword).size());
		check(dropped == 1, "without room for it, the sword should be dropped, but " + dropped + " are there");
	}
}
