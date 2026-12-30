package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.VersionExtraMod;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import org.lwjgl.opengl.GL11;

/**
 * Goes through all blocks, entities, and items of the mod, and what urntt/version-forge adds to them when all of its features
 * are as in the newer version, if that mod is there too. The other tests look at one thing at a time, so they miss what only
 * goes wrong together. Most of that only shows in the log, which {@link LogWatch} watches.
 */
final class VersionExtraEverythingGameTest implements ClientGameTest {
	private static final int GROUND = 4;
	/** Blocks stand in rows of so many, with a gap between them. */
	private static final int COLUMNS = 40;
	private static final int METADATA = 16;
	/** What is thrown or placed stays until so many items were used. */
	private static final int USES_AT_ONCE = 20;
	private static final BlockPos TARGET = new BlockPos(0, GROUND, 2);

	@Override
	public void run(final ClientGameTestContext context) {
		VersionExtraBothModsGameTest.chooseAll(context, VersionExtraBothModsGameTest.NEWER);
		context.createWorld(new WorldSettings(0L, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT).enableCommands());
		TestWorld.moveToOrigin(context);
		for (String rule : new String[] {"doMobSpawning", "doDaylightCycle"}) {
			context.runCommand("gamerule " + rule + " false");
		}
		showBlocks(context);
		showEntities(context);
		showItems(context);
		useItems(context);
		context.leaveWorld();
		VersionExtraBothModsGameTest.chooseAll(context, VersionExtraBothModsGameTest.OLDER);
	}

	private static boolean isOwn(final Object name) {
		return name.toString().startsWith(VersionExtraMod.MOD_ID);
	}

	/** Every state that a block can be saved in, all at once, from above. Then every window that a block opens. */
	private static void showBlocks(final ClientGameTestContext context) {
		Set<IBlockState> states = new LinkedHashSet<>();
		List<Block> blocks = new ArrayList<>();
		for (Block block : Block.blockRegistry) {
			if (!isOwn(Block.blockRegistry.getNameForObject(block))) {
				continue;
			}
			blocks.add(block);
			for (int metadata = 0; metadata < METADATA; metadata++) {
				states.add(block.getStateFromMeta(metadata));
			}
		}
		List<String> unseen = context.computeOnClient(client -> {
			ModelManager models = client.getRenderItem().getItemModelMesher().getModelManager();
			return states.stream().filter(state -> state.getBlock().getRenderType() == 3 && models.getBlockModelShapes().getModelForState(state)
					== models.getMissingModel()).map(Object::toString).collect(Collectors.toList());
		});
		check(unseen.isEmpty(), "every state of a block should have a model, but there are " + unseen);
		context.runOnServer(server -> {
			int index = 0;
			for (IBlockState state : states) {
				BlockPos pos = new BlockPos(index % COLUMNS * 2 - COLUMNS, GROUND + 1, index / COLUMNS * 2 - COLUMNS / 2);
				world(server).setBlockState(pos.down(), Blocks.stone.getDefaultState(), 2);
				// Without telling the others, or some of them would break.
				world(server).setBlockState(pos, state, 2);
				index++;
			}
		});
		look(context, GROUND + COLUMNS, 90.0F);
		context.waitTicks(40);
		context.waitForFrames(2);
		context.tryTakeScreenshot("everything-blocks");
		look(context, GROUND, 30.0F);
		int windows = 0;
		for (Block block : blocks) {
			context.runOnServer(server -> {
				World world = world(server);
				world.setBlockState(TARGET, block.getDefaultState(), 2);
				hold(player(server), null);
				block.onBlockActivated(world, TARGET, world.getBlockState(TARGET), player(server), EnumFacing.NORTH, 0.5F, 0.5F, 0.0F);
			});
			TestWorld.waitForAnswer(context, 1);
			context.waitForFrames(1);
			windows += context.computeOnClient(client -> client.currentScreen == null) ? 0 : 1;
			context.runOnServer(server -> player(server).closeScreen());
			context.runOnClient(client -> client.displayGuiScreen(null));
		}
		LOGGER.info("All {} states of {} blocks are shown, and {} of these open windows", states.size(), blocks.size(), windows);
		check(windows > 5, "more blocks should open windows than " + windows);
		context.runOnServer(server -> world(server).setBlockToAir(TARGET));
		removeEntities(context);
	}

	private static void showEntities(final ClientGameTestContext context) {
		List<String> names = EntityList.stringToClassMapping.keySet().stream().filter(VersionExtraEverythingGameTest::isOwn).sorted()
				.collect(Collectors.toList());
		check(names.size() == 5, "the mod should have five entities, not " + names);
		for (String name : names) {
			context.runCommand("summon " + name + " 0 30 5");
			TestWorld.waitForAnswer(context, 2);
			context.waitForFrames(1);
			removeEntities(context);
		}
	}

	/** Draws every item in every way that the game has, and reads its tooltip. */
	private static void showItems(final ClientGameTestContext context) {
		List<ItemStack> stacks = context.computeOnClient(client -> stacks());
		LOGGER.info("There are {} stacks", stacks.size());
		check(stacks.size() > 150, "there should be more items than " + stacks.size());
		context.runOnClient(client -> stacks.forEach(stack -> show(client, stack)));
	}

	private static void show(final Minecraft client, final ItemStack stack) {
		RenderItem renderer = client.getRenderItem();
		for (TransformType type : TransformType.values()) {
			client.getItemRenderer().renderItem(client.thePlayer, stack, type);
		}
		renderer.renderItemAndEffectIntoGUI(stack, 0, 0);
		renderer.renderItemOverlays(client.fontRendererObj, stack, 0, 0);
		check(!stack.getTooltip(client.thePlayer, true).isEmpty(), "every item should have a tooltip, but not " + stack);
		int error = GL11.glGetError();
		check(error == 0, "drawing " + stack + " should not cause the OpenGL error " + error);
	}

	/** Uses every item on a block and in the air for a moment, and lets players see what comes of it. */
	private static void useItems(final ClientGameTestContext context) {
		List<ItemStack> stacks = context.computeOnClient(client -> stacks());
		for (int start = 0; start < stacks.size(); start += USES_AT_ONCE) {
			List<ItemStack> some = stacks.subList(start, Math.min(start + USES_AT_ONCE, stacks.size()));
			context.runOnServer(server -> some.forEach(stack -> use(world(server), player(server), stack)));
			context.waitTicks(2);
			removeEntities(context);
			context.runOnClient(client -> client.displayGuiScreen(null));
		}
	}

	private static void use(final WorldServer world, final EntityPlayerMP player, final ItemStack stack) {
		world.setBlockState(TARGET.down(), Blocks.grass.getDefaultState(), 2);
		world.setBlockToAir(TARGET);
		hold(player, stack);
		player.theItemInWorldManager.activateBlockOrUseItem(player, world, player.getHeldItem(), TARGET.down(), EnumFacing.UP, 0.5F, 1.0F, 0.5F);
		hold(player, stack);
		player.theItemInWorldManager.tryUseItem(player, world, player.getHeldItem());
		player.onUpdateEntity();
		player.stopUsingItem();
		player.closeScreen();
	}

	private static void hold(final EntityPlayerMP player, final ItemStack stack) {
		player.inventory.setInventorySlotContents(player.inventory.currentItem, stack == null ? null : stack.copy());
	}

	/** Everything of the mod in the creative inventory. */
	private static List<ItemStack> stacks() {
		List<ItemStack> stacks = new ArrayList<>();
		for (Item item : Item.itemRegistry) {
			if (isOwn(Item.itemRegistry.getNameForObject(item)) && item.getCreativeTab() != null) {
				item.getSubItems(item, null, stacks);
			}
		}
		return stacks;
	}

	private static void look(final ClientGameTestContext context, final double y, final float pitch) {
		context.runOnServer(server -> {
			player(server).capabilities.isFlying = true;
			player(server).sendPlayerAbilities();
			player(server).playerNetServerHandler.setPlayerLocation(0.0, y, 0.0, 0.0F, pitch);
		});
		context.waitFor("the place to look from", client -> client.thePlayer.capabilities.isFlying && Math.abs(client.thePlayer.posY - y) < 1.0);
	}

	private static void removeEntities(final ClientGameTestContext context) {
		context.runOnServer(server -> new ArrayList<>(world(server).loadedEntityList).stream().filter(entity -> !(entity instanceof EntityPlayer))
				.forEach(Entity::setDead));
		context.waitTicks(1);
	}
}
