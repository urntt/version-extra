package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.observer.BlockObserver;
import java.util.function.Consumer;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/** Checks when observers give a signal, for how long, and where to. */
final class VersionExtraObserverGameTest implements ClientGameTest {
	/** An observer that looks to the north, on the ground. */
	private static final BlockPos PLACE = new BlockPos(6, 4, 4);
	private static final BlockPos FRONT = PLACE.north();
	private static final BlockPos BEHIND = PLACE.south();
	private static final int ON_TOP = 2;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runCommand("gamerule randomTickSpeed 0");
		context.runOnServer(VersionExtraObserverGameTest::checkBlock);
		checkSignal(context);
		checkPower(context);
		checkChain(context);
		checkMoved(context);
		context.runOnServer(VersionExtraObserverGameTest::checkWire);
		context.leaveWorld();
	}

	private static void checkBlock(final MinecraftServer server) {
		ItemStack stone = new ItemStack(Blocks.cobblestone);
		ItemStack dust = new ItemStack(Items.redstone);
		checkMade(craft(server, stone, stone, stone, dust, dust, new ItemStack(Items.quartz), stone, stone, stone),
				Item.getItemFromBlock(ExtraBlocks.OBSERVER), 1);
		World world = world(server);
		EntityPlayerMP player = player(server);
		StringBuilder facings = new StringBuilder();
		float[][] looks = {{0.0F, 0.0F}, {90.0F, 0.0F}, {180.0F, 30.0F}, {270.0F, 0.0F}, {0.0F, 60.0F}, {0.0F, -60.0F}};
		for (float[] look : looks) {
			player.rotationYaw = look[0];
			player.rotationPitch = look[1];
			ItemStack stack = new ItemStack(ExtraBlocks.OBSERVER);
			player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
			check(stack.onItemUse(player, world, PLACE.down(), EnumFacing.UP, 0.5F, 1.0F, 0.5F), "the observer should be placed");
			IBlockState state = world.getBlockState(PLACE);
			facings.append(state.getValue(BlockObserver.FACING)).append(' ');
			for (boolean isPowered : new boolean[] {false, true}) {
				IBlockState saved = state.withProperty(BlockObserver.POWERED, isPowered);
				check(ExtraBlocks.OBSERVER.getStateFromMeta(ExtraBlocks.OBSERVER.getMetaFromState(saved)) == saved, saved + " should be saved");
			}
			world.setBlockToAir(PLACE);
		}
		player.inventory.clear();
		player.rotationYaw = 0.0F;
		player.rotationPitch = 0.0F;
		check(facings.toString().equals("south west north east down up "), "it should watch what the player looks at, not " + facings);
		check(ExtraBlocks.OBSERVER.getBlockHardness(world, PLACE) == 3.0F && ExtraBlocks.OBSERVER.getHarvestTool(ExtraBlocks.OBSERVER.getDefaultState())
				.equals("pickaxe") && !ExtraBlocks.OBSERVER.getMaterial().isToolNotRequired(), "it should need a pickaxe");
	}

	private static void set(final MinecraftServer server, final BlockPos pos, final IBlockState state) {
		world(server).setBlockState(pos, state);
	}

	private static IBlockState facing(final EnumFacing facing) {
		return ExtraBlocks.OBSERVER.getDefaultState().withProperty(BlockObserver.FACING, facing);
	}

	private static IBlockState wheat(final int age) {
		return Blocks.wheat.getDefaultState().withProperty(BlockCrops.AGE, age);
	}

	private static String isPowered(final MinecraftServer server, final BlockPos pos) {
		IBlockState state = world(server).getBlockState(pos);
		return state.getBlock() != ExtraBlocks.OBSERVER ? "?" : state.getValue(BlockObserver.POWERED) ? "1" : "0";
	}

	/** Whether the observer at {@link #PLACE} is on in each tick from the one on which {@code change} happens. */
	private static String signal(final ClientGameTestContext context, final Consumer<MinecraftServer> change) {
		TestWorld.waitForServer(context, 8);
		return String.join("", TickLog.of(context, 8, change, server -> isPowered(server, PLACE)));
	}

	/** Growing wheat, of which 1.8.9 tells no other block, gives a signal of 2 ticks after 2 ticks; what happens elsewhere does not. */
	private static void checkSignal(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			set(server, FRONT.down(), Blocks.farmland.getDefaultState());
			set(server, FRONT, wheat(0));
			set(server, PLACE, facing(EnumFacing.NORTH));
		});
		String grown = signal(context, server -> world(server).setBlockState(FRONT, wheat(1), ON_TOP));
		String twice = signal(context, server -> {
			world(server).setBlockState(FRONT, wheat(2), ON_TOP);
			world(server).setBlockState(FRONT, wheat(3), ON_TOP);
		});
		String same = signal(context, server -> world(server).setBlockState(FRONT, wheat(3), ON_TOP));
		String gone = signal(context, server -> world(server).setBlockToAir(FRONT));
		String elsewhere = signal(context, server -> {
			for (EnumFacing side : EnumFacing.values()) {
				if (side != EnumFacing.NORTH && side != EnumFacing.DOWN) {
					set(server, PLACE.offset(side), Blocks.stone.getDefaultState());
				}
			}
		});
		String beyond = signal(context, server -> set(server, FRONT.north(), Blocks.stone.getDefaultState()));
		LOGGER.info("An observer when wheat grows, grows twice, stays, is gone, when something happens on its other sides, and further away: "
				+ "{} {} {} {} {} {}", grown, twice, same, gone, elsewhere, beyond);
		check(grown.equals("01100000") && twice.equals("01100000") && same.equals("00000000") && gone.equals("01100000"),
				"a change should be followed by one signal of two ticks, not " + grown + ", " + twice + ", " + same + ", and " + gone);
		check(elsewhere.equals("00000000") && beyond.equals("00000000"), "only the block before it counts, but there were signals " + elsewhere + " and "
				+ beyond);
		context.runOnServer(server -> {
			for (EnumFacing side : EnumFacing.values()) {
				if (side != EnumFacing.DOWN) {
					world(server).setBlockToAir(PLACE.offset(side));
				}
			}
			world(server).setBlockToAir(FRONT.north());
			world(server).setBlockToAir(PLACE);
		});
	}

	/** Lamps right behind it and behind a block there light up, others do not, and they go out if it breaks. */
	private static void checkPower(final ClientGameTestContext context) {
		BlockPos strong = BEHIND.south();
		BlockPos weak = BEHIND.up();
		BlockPos beside = PLACE.east();
		context.runOnServer(server -> {
			set(server, PLACE, facing(EnumFacing.NORTH));
			set(server, BEHIND, Blocks.stone.getDefaultState());
			for (BlockPos lamp : new BlockPos[] {strong, weak, beside}) {
				set(server, lamp, Blocks.redstone_lamp.getDefaultState());
			}
		});
		TestWorld.waitForServer(context, 8);
		String through = String.join(" ", TickLog.of(context, 9, server -> set(server, FRONT, Blocks.stone.getDefaultState()),
				server -> isLit(server, strong) + isLit(server, weak) + isLit(server, beside)));
		LOGGER.info("Lamps behind the block behind it, above that, and beside the observer: {}", through);
		check(through.equals("000 110 110 110 110 110 110 000 000") || through.equals("000 110 110 110 110 110 000 000 000"),
				"it should power the block behind it alone, but the lamps were " + through);
		context.runOnServer(server -> {
			set(server, BEHIND, Blocks.redstone_lamp.getDefaultState());
			world(server).setBlockToAir(strong);
			world(server).setBlockToAir(weak);
		});
		TestWorld.waitForServer(context, 8);
		String direct = String.join("", TickLog.of(context, 3, server -> world(server).setBlockToAir(FRONT),
				server -> isLit(server, BEHIND) + isLit(server, beside)));
		check(direct.equals("001010"), "a lamp right behind it should be lit, but it was " + direct);
		TestWorld.waitForServer(context, 8);

		// It breaks while it is on: who gets its power through a block has to learn of it.
		context.runOnServer(server -> {
			set(server, BEHIND, Blocks.stone.getDefaultState());
			set(server, strong, Blocks.redstone_lamp.getDefaultState());
			set(server, FRONT, Blocks.stone.getDefaultState());
		});
		context.waitFor("the lamp to be lit", client -> isLit(client.getIntegratedServer(), strong).equals("1"));
		context.runOnServer(server -> {
			check(isPowered(server, PLACE).equals("1"), "the observer should still be on");
			world(server).setBlockToAir(PLACE);
		});
		TestWorld.waitForServer(context, 8);
		check(context.computeOnServer(server -> isLit(server, strong)).equals("0"), "the lamp should go out when the observer breaks");
		context.runOnServer(server -> {
			for (BlockPos pos : new BlockPos[] {FRONT, BEHIND, strong, beside}) {
				world(server).setBlockToAir(pos);
			}
		});
	}

	private static String isLit(final MinecraftServer server, final BlockPos lamp) {
		return world(server).getBlockState(lamp).getBlock() == Blocks.lit_redstone_lamp ? "1" : "0";
	}

	/** An observer sees the signal of another one. */
	private static void checkChain(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			set(server, PLACE, facing(EnumFacing.NORTH));
			set(server, BEHIND, facing(EnumFacing.NORTH));
		});
		TestWorld.waitForServer(context, 12);
		String chain = String.join(" ", TickLog.of(context, 8, server -> set(server, FRONT, Blocks.stone.getDefaultState()),
				server -> isPowered(server, PLACE) + isPowered(server, BEHIND)));
		LOGGER.info("Two observers behind each other: {}", chain);
		check(chain.equals("00 10 10 01 01 00 00 00"), "the second one should follow the first, but they were " + chain);
		context.runOnServer(server -> {
			world(server).setBlockToAir(FRONT);
			world(server).setBlockToAir(BEHIND);
			world(server).setBlockToAir(PLACE);
		});
	}

	/** One that a piston has moved gives a signal. One that was moved while it gave one stops, without another one. */
	private static void checkMoved(final ClientGameTestContext context) {
		BlockPos piston = PLACE.west();
		BlockPos moved = PLACE.east();
		for (boolean wasOn : new boolean[] {false, true}) {
			context.runOnServer(server -> {
				set(server, piston, Blocks.piston.getDefaultState().withProperty(BlockPistonBase.FACING, EnumFacing.EAST));
				world(server).setBlockState(PLACE, facing(EnumFacing.UP).withProperty(BlockObserver.POWERED, wasOn), ON_TOP);
			});
			TestWorld.waitForServer(context, 4);
			String signals = String.join("", TickLog.of(context, 14, server -> {
				if (wasOn) {
					world(server).setBlockState(PLACE, facing(EnumFacing.UP).withProperty(BlockObserver.POWERED, true), ON_TOP);
				}
				set(server, piston.west(), Blocks.redstone_block.getDefaultState());
			}, server -> isPowered(server, moved)));
			LOGGER.info("An observer that a piston moves while it is {}: {}", wasOn ? "on" : "off", signals);
			String after = signals.replace("?", "");
			check(signals.startsWith("?") && after.matches(wasOn ? "0+" : "0+110+"), "after the move, it should give " + (wasOn ? "no" : "one")
					+ " signal, not " + signals);
			context.runOnServer(server -> {
				for (BlockPos pos : new BlockPos[] {piston.west(), piston, PLACE, moved}) {
					world(server).setBlockToAir(pos);
				}
			});
			TestWorld.waitForServer(context, 8);
		}
	}

	/** Redstone wire only turns to its back. */
	private static void checkWire(final MinecraftServer server) {
		World world = world(server);
		set(server, PLACE, facing(EnumFacing.NORTH));
		StringBuilder connected = new StringBuilder();
		for (EnumFacing side : EnumFacing.HORIZONTALS) {
			BlockPos pos = PLACE.offset(side);
			world.setBlockState(pos, Blocks.redstone_wire.getDefaultState());
			String wire = Blocks.redstone_wire.getActualState(world.getBlockState(pos), world, pos).toString();
			boolean isTurned = wire.contains(side.getOpposite() + "=side");
			connected.append(side).append(isTurned ? "+ " : "- ");
			world.setBlockToAir(pos);
		}
		check(connected.toString().equals("south+ west- north- east- "), "wire should only turn to its back, not " + connected);
		world.setBlockToAir(PLACE);
	}
}
