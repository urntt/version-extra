package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.barrel.BlockBarrel;
import com.urntt.versionextra.barrel.TileEntityBarrel;
import com.urntt.versionextra.block.ExtraBlocks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.ContainerPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/** Checks the blocks and items that hold others. */
final class VersionExtraStorageGameTest implements ClientGameTest {
	private static final BlockPos PLACE = new BlockPos(2, 5, 2);
	private static final int LAST_SLOT = 26;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraStorageGameTest::checkBarrel);
		checkBarrelWindow(context);
		context.runOnServer(VersionExtraStorageGameTest::checkBarrelContents);
		context.leaveWorld();
	}

	private static void checkBarrel(final MinecraftServer server) {
		ItemStack planks = new ItemStack(Blocks.planks, 1, 2);
		ItemStack slab = new ItemStack(Blocks.wooden_slab, 1, 4);
		checkMade(craft(server, planks, slab, planks, planks, null, planks, planks, slab, planks), Item.getItemFromBlock(ExtraBlocks.BARREL), 1);
		World world = world(server);
		check(ExtraBlocks.BARREL.getBlockHardness(world, PLACE) == 2.5F && ExtraBlocks.BARREL.getMaterial().isToolNotRequired()
				&& new ItemStack(Items.iron_axe).getStrVsBlock(ExtraBlocks.BARREL) == 6.0F
				&& TileEntityFurnace.getItemBurnTime(new ItemStack(ExtraBlocks.BARREL)) == 300, "a barrel should break and burn like wood");
		EntityPlayerMP player = player(server);
		StringBuilder facings = new StringBuilder();
		float[][] looks = {{0.0F, 0.0F}, {90.0F, 0.0F}, {180.0F, 30.0F}, {270.0F, 0.0F}, {0.0F, 60.0F}, {0.0F, -60.0F}};
		for (float[] look : looks) {
			player.rotationYaw = look[0];
			player.rotationPitch = look[1];
			ItemStack stack = new ItemStack(ExtraBlocks.BARREL);
			player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
			world.setBlockState(PLACE.down(), Blocks.stone.getDefaultState());
			check(stack.onItemUse(player, world, PLACE.down(), EnumFacing.UP, 0.5F, 1.0F, 0.5F), "the barrel should be placed");
			IBlockState state = world.getBlockState(PLACE);
			facings.append(state.getValue(BlockBarrel.FACING)).append(' ');
			for (boolean isOpen : new boolean[] {false, true}) {
				IBlockState saved = state.withProperty(BlockBarrel.OPEN, isOpen);
				check(ExtraBlocks.BARREL.getStateFromMeta(ExtraBlocks.BARREL.getMetaFromState(saved)) == saved, saved + " should be saved");
			}
			world.setBlockToAir(PLACE);
		}
		player.inventory.clear();
		player.rotationYaw = 0.0F;
		player.rotationPitch = 0.0F;
		check(facings.toString().equals("north east south west up down "), "the lid should be towards the player, not " + facings);
	}

	/** A barrel opens under a block, looks and sounds open until the last one leaves, and shows itself as a chest. */
	private static void checkBarrelWindow(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			World world = world(server);
			world.setBlockState(PLACE, ExtraBlocks.BARREL.getDefaultState().withProperty(BlockBarrel.FACING, EnumFacing.UP));
			world.setBlockState(PLACE.up(), Blocks.stone.getDefaultState());
			barrel(server).setInventorySlotContents(LAST_SLOT, new ItemStack(Items.apple, 5));
		});
		TestWorld.waitForAnswer(context, 2);
		PlayedSounds.take(context);
		open(context);
		context.waitFor("the barrel's window", client -> client.currentScreen instanceof GuiChest
				&& client.thePlayer.openContainer.getSlot(LAST_SLOT).getHasStack());
		String title = context.computeOnClient(client -> ((ContainerChest) client.thePlayer.openContainer).getLowerChestInventory().getDisplayName()
				.getUnformattedText());
		check(title.equals("Barrel"), "the window should be called Barrel, not " + title);
		TestWorld.waitForAnswer(context, 12);
		check(isOpen(context), "the barrel should look open while someone looks into it");
		context.runOnClient(client -> client.thePlayer.closeScreen());
		TestWorld.waitForAnswer(context, 3);
		check(!isOpen(context), "the barrel should look closed again");
		String heard = PlayedSounds.takeNames(context, "block.barrel.");
		check(heard.equals("open close"), "opening and closing should be heard once each, not \"" + heard + "\"");

		// Someone who is gone without closing it, as after an error, does not keep it open.
		open(context);
		TestWorld.waitForAnswer(context, 2);
		check(isOpen(context), "the barrel should be open again");
		context.runOnServer(server -> player(server).openContainer = player(server).inventoryContainer);
		TestWorld.waitForAnswer(context, 8);
		check(!isOpen(context), "the barrel should close when nobody is there");
		context.runOnClient(client -> client.thePlayer.closeScreen());
		TestWorld.waitForAnswer(context, 3);
		check(context.<Boolean>computeOnServer(server -> player(server).openContainer instanceof ContainerPlayer), "the window should be closed");

		// Spectators look into it without opening it.
		context.runCommand("gamemode spectator @a");
		PlayedSounds.take(context);
		open(context);
		TestWorld.waitForAnswer(context, 3);
		String lid = PlayedSounds.takeNames(context, "block.barrel.");
		check(!isOpen(context) && lid.isEmpty(), "a spectator should not open the lid, not even for a moment, but it sounds like \"" + lid + "\"");
		context.runOnClient(client -> client.thePlayer.closeScreen());
		context.runCommand("gamemode creative @a");
		context.runCommand("tp @a 0.5 4 0.5 0 0");
		TestWorld.waitForAnswer(context, 3);
		PlayedSounds.take(context);
	}

	private static void open(final ClientGameTestContext context) {
		context.runOnServer(server -> ExtraBlocks.BARREL.onBlockActivated(world(server), PLACE, world(server).getBlockState(PLACE), player(server),
				EnumFacing.UP, 0.5F, 1.0F, 0.5F));
	}

	private static boolean isOpen(final ClientGameTestContext context) {
		boolean isOpen = context.computeOnServer(server -> world(server).getBlockState(PLACE).getValue(BlockBarrel.OPEN));
		boolean isShown = context.computeOnClient(client -> client.theWorld.getBlockState(PLACE).getValue(BlockBarrel.OPEN));
		check(isOpen == isShown, "the client should show whether the barrel is open");
		return isOpen;
	}

	private static TileEntityBarrel barrel(final MinecraftServer server) {
		return (TileEntityBarrel) world(server).getTileEntity(PLACE);
	}

	/** What was in it stays there while it opens, is saved, is measured by comparators, and falls out when it breaks. */
	private static void checkBarrelContents(final MinecraftServer server) {
		World world = world(server);
		TileEntityBarrel barrel = barrel(server);
		check(barrel != null && barrel.getStackInSlot(LAST_SLOT).stackSize == 5, "the items should still be there");
		check(ExtraBlocks.BARREL.hasComparatorInputOverride() && ExtraBlocks.BARREL.getComparatorInputOverride(world, PLACE) == 1,
				"a comparator should see the 5 items");
		barrel.setCustomName("Apples");
		NBTTagCompound tag = new NBTTagCompound();
		barrel.writeToNBT(tag);
		TileEntityBarrel loaded = new TileEntityBarrel();
		loaded.readFromNBT(tag);
		check(tag.getString("id").equals("version-extra:barrel") && loaded.getName().equals("Apples")
				&& ItemStack.areItemStacksEqual(loaded.getStackInSlot(LAST_SLOT), new ItemStack(Items.apple, 5)), "a barrel should be saved, not " + tag);
		check(barrel.decrStackSize(LAST_SLOT, 2).stackSize == 2 && barrel.getStackInSlot(LAST_SLOT).stackSize == 3
				&& barrel.decrStackSize(LAST_SLOT, 9).stackSize == 3 && barrel.getStackInSlot(LAST_SLOT) == null, "items should be taken out");
		barrel.setInventorySlotContents(0, new ItemStack(Items.apple, 7));
		world.setBlockToAir(PLACE);
		int apples = world.loadedEntityList.stream().filter(EntityItem.class::isInstance).map(item -> ((EntityItem) item).getEntityItem())
				.filter(stack -> stack.getItem() == Items.apple).mapToInt(stack -> stack.stackSize).sum();
		LOGGER.info("A broken barrel dropped {} apples", apples);
		check(apples == 7, "the 7 apples should fall out, not " + apples);
		world.setBlockToAir(PLACE.up());
	}
}
