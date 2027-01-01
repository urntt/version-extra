package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.block.ExtraBlocks;
import net.minecraft.block.Block;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Loader;

/** Checks what magma does together with urntt/version-forge: it pulls down what is in the water above it, and boots with Frost Walker stand it. */
final class VersionExtraBothModsMagmaGameTest implements ClientGameTest {
	private static final BlockPos PLACE = new BlockPos(3, 3, 3);
	private static final int DEPTH = 10;
	private static final int SINKING_TICKS = 8;
	/** For two hits, and not for a third. */
	private static final int STANDING_TICKS = 16;
	private static final int BOOTS = 36;

	@Override
	public void run(final ClientGameTestContext context) {
		if (!Loader.isModLoaded("version")) {
			LOGGER.info("urntt/version-forge is not here, so there is nothing to check with it");
			return;
		}
		context.createWorld();
		TestWorld.moveToOrigin(context);
		checkColumn(context);
		checkBoots(context);
		context.leaveWorld();
	}

	/** How far an item sinks in deep water above {@code ground}. */
	private static double sink(final ClientGameTestContext context, final Block ground) {
		int id = context.computeOnServer(server -> {
			World world = world(server);
			for (BlockPos pos : BlockPos.getAllInBox(PLACE.add(-1, 0, -1), PLACE.add(1, DEPTH, 1))) {
				boolean isMiddle = pos.getX() == PLACE.getX() && pos.getZ() == PLACE.getZ();
				world.setBlockState(pos, (isMiddle && pos.getY() > PLACE.getY() ? Blocks.water : Blocks.glass).getDefaultState());
			}
			world.setBlockState(PLACE, ground.getDefaultState());
			EntityItem item = new EntityItem(world, PLACE.getX() + 0.5, PLACE.getY() + DEPTH - 1.0, PLACE.getZ() + 0.5, new ItemStack(Items.stick));
			item.motionX = 0.0;
			item.motionY = 0.0;
			item.motionZ = 0.0;
			world.spawnEntityInWorld(item);
			return item.getEntityId();
		});
		TestWorld.waitForServer(context, SINKING_TICKS);
		return context.computeOnServer(server -> {
			EntityItem item = (EntityItem) world(server).getEntityByID(id);
			double sunk = (PLACE.getY() + DEPTH - 1.0 - item.posY) / item.ticksExisted;
			item.setDead();
			return sunk;
		});
	}

	private static void checkColumn(final ClientGameTestContext context) {
		VersionExtraBothModsGameTest.choose(context, "BUBBLE_COLUMNS", VersionExtraBothModsGameTest.NEWER);
		double onStone = sink(context, Blocks.stone);
		double onMagma = sink(context, ExtraBlocks.MAGMA_BLOCK);
		VersionExtraBothModsGameTest.choose(context, "BUBBLE_COLUMNS", VersionExtraBothModsGameTest.OLDER);
		double older = sink(context, ExtraBlocks.MAGMA_BLOCK);
		LOGGER.info("How far an item sinks in a tick: {} above stone, {} above magma, and {} above magma without columns", onStone, onMagma, older);
		check(onMagma > onStone * 1.3, "magma should pull an item down, but it sinks by " + onMagma + " instead of " + onStone);
		check(Math.abs(older - onStone) < onStone * 0.3, "there should be no columns in 1.8.9, but an item sinks by " + older + " instead of " + onStone);
		context.runOnServer(server -> BlockPos.getAllInBox(PLACE.add(-1, 1, -1), PLACE.add(1, DEPTH, 1)).forEach(world(server)::setBlockToAir));
	}

	/** The health that the player loses on {@code ground}. */
	private static float stand(final ClientGameTestContext context, final Block ground) {
		context.runOnServer(server -> BlockPos.getAllInBox(PLACE.add(-1, 0, -1), PLACE.add(1, 0, 1)).forEach(
				pos -> world(server).setBlockState(pos, ground.getDefaultState())));
		context.runCommand("tp @a 3.5 4 3.5 0 0");
		TestWorld.waitForAnswer(context, 5);
		context.runOnServer(server -> {
			player(server).setHealth(player(server).getMaxHealth());
			player(server).hurtResistantTime = 0;
		});
		TestWorld.waitForServer(context, STANDING_TICKS);
		float lost = context.computeOnServer(server -> player(server).getMaxHealth() - player(server).getHealth());
		context.runCommand("tp @a 0.5 4 0.5 0 0");
		TestWorld.waitForAnswer(context, 3);
		return lost;
	}

	private static void checkBoots(final ClientGameTestContext context) {
		context.runCommand("gamemode 0 @a");
		for (boolean isEnchanted : new boolean[] {false, true}) {
			context.runOnServer(server -> {
				ItemStack boots = new ItemStack(Items.leather_boots);
				if (isEnchanted) {
					boots.addEnchantment(Enchantment.getEnchantmentByLocation("frost_walker"), 1);
				}
				player(server).inventory.setInventorySlotContents(BOOTS, boots);
			});
			for (Block ground : new Block[] {ExtraBlocks.MAGMA_BLOCK, ExtraBlocks.CAMPFIRE}) {
				for (String version : new String[] {VersionExtraBothModsGameTest.NEWER, VersionExtraBothModsGameTest.OLDER}) {
					VersionExtraBothModsGameTest.choose(context, "WALKER_ENCHANTS", version);
					float lost = stand(context, ground);
					boolean isSafe = isEnchanted && version.equals(VersionExtraBothModsGameTest.NEWER);
					String what = ground.getLocalizedName() + " with" + (isEnchanted ? " Frost Walker" : " bare boots") + " as in " + version;
					LOGGER.info("The health that a player loses on {}: {}", what, lost);
					check(isSafe ? lost == 0.0F : lost > 0.5F, "a player should " + (isSafe ? "not " : "") + "be hurt on " + what + ", but loses " + lost);
				}
			}
		}
		context.runOnServer(server -> player(server).inventory.setInventorySlotContents(BOOTS, null));
		VersionExtraBothModsGameTest.choose(context, "WALKER_ENCHANTS", VersionExtraBothModsGameTest.OLDER);
		context.runCommand("gamemode 1 @a");
	}
}
