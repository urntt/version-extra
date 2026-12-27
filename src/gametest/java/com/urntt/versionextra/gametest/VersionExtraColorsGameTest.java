package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.checkSmelted;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.block.BlockGlazedTerracotta;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.concrete.BlockConcretePowder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockColored;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/** Checks concrete, its powder, and glazed terracotta in all colors. */
final class VersionExtraColorsGameTest implements ClientGameTest {
	private static final BlockPos PLACE = new BlockPos(4, 4, 4);
	private static final BlockPos PISTON = new BlockPos(4, 4, -6);
	private static final int PISTON_TICKS = 8;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraColorsGameTest::checkRecipes);
		context.runOnServer(VersionExtraColorsGameTest::checkBlocks);
		context.runOnServer(VersionExtraColorsGameTest::checkWater);
		checkFalling(context);
		context.runOnServer(VersionExtraColorsGameTest::checkFacings);
		checkPistons(context);
		context.runOnClient(client -> {
			IBlockState state = ExtraBlocks.glazedTerracotta(EnumDyeColor.RED).getDefaultState();
			StringBuilder corners = new StringBuilder();
			for (EnumFacing facing : EnumFacing.HORIZONTALS) {
				IBakedModel model = client.getBlockRendererDispatcher().getBlockModelShapes()
						.getModelForState(state.withProperty(BlockGlazedTerracotta.FACING, facing));
				corners.append(corner(model.getFaceQuads(EnumFacing.UP).get(0))).append(' ');
			}
			LOGGER.info("Where the corner of the pattern is on top, facing south, west, north, and east: {}", corners);
			check(corners.toString().equals("00 10 11 01 "), "the pattern should turn with the block, but its corner is at " + corners);
		});
		context.leaveWorld();
	}

	/** Which corner of the block has the upper left corner of the texture. */
	private static String corner(final BakedQuad quad) {
		int[] data = quad.getVertexData();
		int size = data.length / 4;
		int best = 0;
		for (int vertex = 1; vertex < 4; vertex++) {
			if (Float.intBitsToFloat(data[vertex * size + 4]) + Float.intBitsToFloat(data[vertex * size + 5])
					< Float.intBitsToFloat(data[best * size + 4]) + Float.intBitsToFloat(data[best * size + 5])) {
				best = vertex;
			}
		}
		return "" + Math.round(Float.intBitsToFloat(data[best * size])) + Math.round(Float.intBitsToFloat(data[best * size + 2]));
	}

	private static void checkRecipes(final MinecraftServer server) {
		ItemStack sand = new ItemStack(Blocks.sand);
		ItemStack gravel = new ItemStack(Blocks.gravel);
		for (EnumDyeColor color : EnumDyeColor.values()) {
			ItemStack powder = craft(server, gravel, sand, gravel, sand, new ItemStack(Items.dye, 1, color.getDyeDamage()), sand, gravel, sand, gravel);
			checkMade(powder, Item.getItemFromBlock(ExtraBlocks.CONCRETE_POWDER), 8);
			check(powder.getMetadata() == color.getMetadata(), "the powder should be " + color + ", not " + powder);
			checkSmelted(new ItemStack(Blocks.stained_hardened_clay, 1, color.getMetadata()),
					Item.getItemFromBlock(ExtraBlocks.glazedTerracotta(color)), 0.1F);
		}
		check(craft(server, new ItemStack(Blocks.sand, 1, 1), sand, sand, sand, gravel, gravel, gravel, gravel, new ItemStack(Items.dye)) == null,
				"red sand should not make concrete powder");
	}

	private static void checkBlocks(final MinecraftServer server) {
		World world = world(server);
		check(hardness(world, ExtraBlocks.CONCRETE).equals("1.8 1.8 pickaxe false") && hardness(world, ExtraBlocks.CONCRETE_POWDER).equals("0.5 0.5 shovel true")
				&& hardness(world, ExtraBlocks.glazedTerracotta(EnumDyeColor.PINK)).equals("1.4 1.4 pickaxe false"),
				"concrete, its powder, and glazed terracotta are " + hardness(world, ExtraBlocks.CONCRETE) + ", "
						+ hardness(world, ExtraBlocks.CONCRETE_POWDER) + ", " + hardness(world, ExtraBlocks.glazedTerracotta(EnumDyeColor.PINK)));
		for (EnumDyeColor color : EnumDyeColor.values()) {
			for (IBlockState state : new IBlockState[] {concrete(color), powder(color)}) {
				check(state.getBlock().getStateFromMeta(state.getBlock().getMetaFromState(state)) == state
						&& state.getBlock().damageDropped(state) == color.getMetadata() && state.getBlock().getMapColor(state) == color.getMapColor(),
						state + " should keep its color");
			}
		}
	}

	private static String hardness(final World world, final Block block) {
		return block.getBlockHardness(world, PLACE) + " " + Math.round(block.getExplosionResistance(null) * 10.0F) / 10.0F + " "
				+ block.getHarvestTool(block.getDefaultState()) + " " + block.getMaterial().isToolNotRequired();
	}

	private static IBlockState concrete(final EnumDyeColor color) {
		return ExtraBlocks.CONCRETE.getDefaultState().withProperty(BlockColored.COLOR, color);
	}

	private static IBlockState powder(final EnumDyeColor color) {
		return ExtraBlocks.CONCRETE_POWDER.getDefaultState().withProperty(BlockConcretePowder.COLOR, color);
	}

	private static void place(final MinecraftServer server, final Block block, final int meta) {
		EntityPlayerMP player = player(server);
		ItemStack stack = new ItemStack(block, 1, meta);
		player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
		check(stack.onItemUse(player, world(server), PLACE.down(), EnumFacing.UP, 0.5F, 1.0F, 0.5F), "the block should be placed");
		player.inventory.clear();
	}

	/** Water beside, above, and in the place of the powder makes it hard, water below it does not. */
	private static void checkWater(final MinecraftServer server) {
		World world = world(server);
		place(server, ExtraBlocks.CONCRETE_POWDER, EnumDyeColor.CYAN.getMetadata());
		check(world.getBlockState(PLACE) == powder(EnumDyeColor.CYAN), "powder should be placed, not " + world.getBlockState(PLACE));
		world.setBlockState(PLACE.down(), Blocks.water.getDefaultState());
		check(world.getBlockState(PLACE) == powder(EnumDyeColor.CYAN), "water below should not matter, but it is " + world.getBlockState(PLACE));
		world.setBlockState(PLACE.down(), Blocks.grass.getDefaultState());
		world.setBlockState(PLACE.east(), Blocks.water.getDefaultState());
		check(world.getBlockState(PLACE) == concrete(EnumDyeColor.CYAN), "water should make the powder hard, not " + world.getBlockState(PLACE));
		world.setBlockToAir(PLACE);
		place(server, ExtraBlocks.CONCRETE_POWDER, EnumDyeColor.LIME.getMetadata());
		check(world.getBlockState(PLACE) == concrete(EnumDyeColor.LIME), "powder beside water should be hard at once, not " + world.getBlockState(PLACE));
		world.setBlockToAir(PLACE.east());
		world.setBlockState(PLACE, Blocks.water.getDefaultState());
		place(server, ExtraBlocks.CONCRETE_POWDER, EnumDyeColor.RED.getMetadata());
		check(world.getBlockState(PLACE) == concrete(EnumDyeColor.RED), "powder in water should be hard at once, not " + world.getBlockState(PLACE));
		world.setBlockToAir(PLACE);
	}

	/** Powder falls to the ground, stops at the surface of water however fast it is, and hardens where it lands beside water. */
	private static void checkFalling(final ClientGameTestContext context) {
		fall(context, 3);
		check(state(context, PLACE) == powder(EnumDyeColor.PURPLE), "the powder should have fallen, not " + state(context, PLACE));
		context.runOnServer(server -> {
			world(server).setBlockToAir(PLACE);
			for (int depth = 0; depth < 3; depth++) {
				for (EnumFacing side : EnumFacing.HORIZONTALS) {
					world(server).setBlockState(PLACE.up(depth).offset(side), Blocks.stone.getDefaultState());
				}
				world(server).setBlockState(PLACE.up(depth), Blocks.water.getDefaultState());
			}
		});
		for (int height : new int[] {5, 70}) {
			fall(context, height);
			StringBuilder column = new StringBuilder();
			for (int y = 0; y < 4; y++) {
				column.append(state(context, PLACE.up(y)).getBlock().getUnlocalizedName().replaceAll(".*\\.", "")).append(' ');
			}
			LOGGER.info("After powder fell {} blocks deep into water, there are {}", height, column);
			check(column.toString().equals("water water concrete air ") && state(context, PLACE.up(2)) == concrete(EnumDyeColor.PURPLE),
					"the powder should be hard at the surface, but there are " + column);
			context.runOnServer(server -> world(server).setBlockState(PLACE.up(2), Blocks.water.getDefaultState()));
		}
		// So fast that it is at the ground a tick after it was above the water.
		context.runOnServer(server -> {
			EntityFallingBlock falling = new EntityFallingBlock(world(server), 0.5 + PLACE.getX(), 3.4 + PLACE.getY(), 0.5 + PLACE.getZ(),
					powder(EnumDyeColor.PURPLE));
			falling.fallTime = 1;
			falling.motionY = -3.0;
			falling.onUpdate();
			check(falling.isDead && world(server).getBlockState(PLACE.up(2)) == concrete(EnumDyeColor.PURPLE)
					&& world(server).getBlockState(PLACE).getBlock() == Blocks.water, "fast powder should be hard at the surface too, but it is at " + falling.posY);
			world(server).setBlockState(PLACE.up(2), Blocks.water.getDefaultState());
		});
		context.runOnServer(server -> {
			for (int depth = 0; depth < 3; depth++) {
				world(server).setBlockToAir(PLACE.up(depth));
				for (EnumFacing side : EnumFacing.HORIZONTALS) {
					world(server).setBlockToAir(PLACE.up(depth).offset(side));
				}
			}
			world(server).setBlockState(PLACE.down().west(), Blocks.water.getDefaultState());
			world(server).setBlockToAir(PLACE.down());
			world(server).setBlockState(PLACE.down(2), Blocks.stone.getDefaultState());
			// The water does not flow to its side before the powder is there.
			world(server).setBlockState(PLACE.down(), powder(EnumDyeColor.PURPLE), 2);
			((BlockConcretePowder) ExtraBlocks.CONCRETE_POWDER).onEndFalling(world(server), PLACE.down());
		});
		check(state(context, PLACE.down()) == concrete(EnumDyeColor.PURPLE), "powder that lands beside water should be hard, not "
				+ state(context, PLACE.down()));
		context.runOnServer(server -> {
			world(server).setBlockState(PLACE.down(), Blocks.grass.getDefaultState());
			world(server).setBlockState(PLACE.down().west(), Blocks.grass.getDefaultState());
		});
	}

	/** Puts powder into the air and waits until it has landed. */
	private static void fall(final ClientGameTestContext context, final int height) {
		context.runOnServer(server -> world(server).setBlockState(PLACE.up(height), powder(EnumDyeColor.PURPLE)));
		TestWorld.waitForServer(context, 4);
		for (int ticks = 0; context.computeOnServer(server -> world(server).loadedEntityList.stream().anyMatch(EntityFallingBlock.class::isInstance)
				|| !world(server).isAirBlock(PLACE.up(height))); ticks++) {
			check(ticks < 200, "the powder should land");
			context.waitTick();
		}
	}

	private static IBlockState state(final ClientGameTestContext context, final BlockPos pos) {
		return context.computeOnServer(server -> world(server).getBlockState(pos));
	}

	private static void checkFacings(final MinecraftServer server) {
		StringBuilder facings = new StringBuilder();
		for (float yaw : new float[] {0.0F, 90.0F, 180.0F, 270.0F}) {
			player(server).rotationYaw = yaw;
			place(server, ExtraBlocks.glazedTerracotta(EnumDyeColor.BLUE), 0);
			IBlockState state = world(server).getBlockState(PLACE);
			facings.append(state.getValue(BlockGlazedTerracotta.FACING)).append(' ');
			check(state.getBlock().getStateFromMeta(state.getBlock().getMetaFromState(state)) == state, "the direction should be saved");
			world(server).setBlockToAir(PLACE);
		}
		player(server).rotationYaw = 0.0F;
		check(facings.toString().equals("north east south west "), "glazed terracotta should face the player, not " + facings);
	}

	/** Pistons push glazed terracotta but do not pull it, and slime blocks do not take it along, in contrast to stone. */
	private static void checkPistons(final ClientGameTestContext context) {
		for (Block block : new Block[] {Blocks.stone, ExtraBlocks.glazedTerracotta(EnumDyeColor.GREEN)}) {
			boolean isStone = block == Blocks.stone;
			String pushed = move(context, "BS..", "", block);
			String withSlime = move(context, "SB..", "B", block);
			LOGGER.info("What a sticky piston does with {}: {}; what a slime block does: {}", block.getUnlocalizedName(), pushed, withSlime);
			check(pushed.equals(isStone ? ".BS. B.S. ...." : ".BS. .BS. ...."), "a sticky piston should push it"
					+ (isStone ? " and pull it" : " only") + ", but the row was " + pushed);
			check(withSlime.equals(isStone ? ".SB. SB.. .B.." : ".SB. S.B. B..."), "a slime block should " + (isStone ? "" : "not ")
					+ "take it along, but the rows were " + withSlime);
		}
	}

	/**
	 * Puts blocks before a sticky piston: B is {@code block} and S slime; {@code beside} are those at the side of the row.
	 * Returns the row when the piston is extended, when it is back, and the one beside while it was extended.
	 */
	private static String move(final ClientGameTestContext context, final String row, final String beside, final Block block) {
		context.runOnServer(server -> {
			World world = world(server);
			for (int x = 0; x < 6; x++) {
				world.setBlockToAir(PISTON.add(x, 1, 0));
				world.setBlockToAir(PISTON.add(x, 1, 1));
			}
			world.setBlockState(PISTON.up(), Blocks.sticky_piston.getDefaultState().withProperty(BlockPistonBase.FACING, EnumFacing.EAST));
			fillRow(world, PISTON.add(1, 1, 0), row, block);
			fillRow(world, PISTON.add(1, 1, 1), beside, block);
			world.setBlockState(PISTON.add(-1, 1, 0), Blocks.redstone_block.getDefaultState());
		});
		TestWorld.waitForServer(context, PISTON_TICKS);
		String extended = context.computeOnServer(server -> readRow(world(server), PISTON.add(1, 1, 0), block));
		String besideExtended = context.computeOnServer(server -> readRow(world(server), PISTON.add(1, 1, 1), block));
		context.runOnServer(server -> world(server).setBlockToAir(PISTON.add(-1, 1, 0)));
		TestWorld.waitForServer(context, PISTON_TICKS);
		String back = context.computeOnServer(server -> readRow(world(server), PISTON.add(1, 1, 0), block));
		context.runOnServer(server -> world(server).setBlockToAir(PISTON.up()));
		return extended + " " + back + " " + besideExtended;
	}

	private static void fillRow(final World world, final BlockPos start, final String row, final Block block) {
		for (int x = 0; x < row.length(); x++) {
			if (row.charAt(x) != '.') {
				world.setBlockState(start.east(x), (row.charAt(x) == 'S' ? Blocks.slime_block : block).getDefaultState());
			}
		}
	}

	private static String readRow(final World world, final BlockPos start, final Block block) {
		StringBuilder row = new StringBuilder();
		for (int x = 0; x < 4; x++) {
			Block found = world.getBlockState(start.east(x)).getBlock();
			row.append(found == Blocks.slime_block ? 'S' : found == block ? 'B' : '.');
		}
		return row.toString();
	}
}
