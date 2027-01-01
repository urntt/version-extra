package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.waitForAnswer;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.height.HeightRange;
import com.urntt.versionextra.height.Heights;
import com.urntt.versionextra.height.Sections;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import java.util.Arrays;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S21PacketChunkData;
import net.minecraft.network.play.server.S26PacketMapChunkBulk;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ClassInheritanceMultiMap;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/** Checks that the overworld has room for blocks from -64 to 319: what is there, how light it is, and that it stays. */
final class VersionExtraHeightGameTest implements ClientGameTest {
	/** How long a change may take to the client while the computer is busy. */
	private static final int SLOW_TICKS = 60;
	private static final int BOTTOM = -64;
	private static final int TOP = 319;
	private static final int NETHER = -1;
	private static final int COMPOUND = 10;
	/** Below the ground of a superflat world, which ends at 0. */
	private static final BlockPos ROOM = new BlockPos(8, -40, 8);
	private static final int CHUNK = 16;
	/** How many sections the chunks of 1.8.9 have. */
	private static final int SECTIONS_BEFORE = 16;
	private static final int FULL_CHUNKS = 12;
	private static final int FULL_LIGHT = 15;
	private static final int TORCH_LIGHT = 14;
	/** The height of the lowest block that the world is made with. */
	private static final int BEDROCK = 0;
	private static final int[] SIGNS = {-45, 5, 290};
	/** The largest packet that a client takes from a server ({@code NettyCompressionDecoder}). */
	private static final int LARGEST_PACKET = 2097152;
	/** More bytes than any other chunk of the test has. */
	private static final int FULL_CHUNK = 200000;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		checkHeights(context);
		checkEnds(context);
		checkLight(context);
		checkManyChanges(context);
		checkEntities(context);
		checkSaved(context);
		checkFullChunks(context);
		checkSharedClasses(context);
		context.leaveWorld();
	}

	/** A chunk must not be lost because the other side looks up entities of a new class while it is made. */
	private static void checkSharedClasses(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			Set<?> known = (Set<?>) Internals.get(null, ClassInheritanceMultiMap.class, "field_181158_a");
			check(!known.isEmpty(), "the game should know classes of entities by now");
			int before = known.size();
			Iterator<?> classes = known.iterator();
			new ClassInheritanceMultiMap<>(Object.class).getByClass(VersionExtraHeightGameTest.class).iterator();
			check(known.size() == before + 1, "looking up a new class should add it");
			try {
				classes.next();
			} catch (ConcurrentModificationException e) {
				check(false, "the client and the server should be able to use the list of classes at the same time");
			}
		});
	}

	/** Looks at the same on both sides. */
	private static <T> void checkBoth(final ClientGameTestContext context, final Function<World, T> look, final T expected, final String what) {
		waitForAnswer(context, 2);
		T server = context.computeOnServer(running -> look.apply(world(running)));
		T client = context.computeOnClient(running -> look.apply(running.theWorld));
		for (int tick = 0; tick < SLOW_TICKS && !expected.equals(client); tick++) {
			context.waitTick();
			client = context.computeOnClient(running -> look.apply(running.theWorld));
		}
		LOGGER.info("{}: {} on the server, {} on the client", what, server, client);
		check(expected.equals(server) && expected.equals(client), what + " should be " + expected + ", not " + server + " and " + client);
	}

	private static void checkHeights(final ClientGameTestContext context) {
		checkBoth(context, world -> Heights.bottom(world) + " to " + (Heights.top(world) - 1) + ", " + world.getHeight() + ", " + world.getActualHeight(),
				"-64 to 319, 320, 320", "the overworld");
		context.runOnServer(server -> {
			for (int dimension : new int[] {NETHER, 1}) {
				WorldServer other = server.worldServerForDimension(dimension);
				check(Heights.bottom(other) == 0 && Heights.top(other) == HeightRange.OLD.top() && other.getHeight() == HeightRange.OLD.top()
						&& other.getChunkFromChunkCoords(0, 0).getBlockStorageArray().length == CHUNK
						&& !other.setBlockState(new BlockPos(0, -1, 0), Blocks.stone.getDefaultState()), "dimension " + dimension + " should stay as it is");
			}
			Chunk chunk = world(server).getChunkFromChunkCoords(0, 0);
			check(chunk.getBlock(3, BEDROCK, 3) == Blocks.bedrock, "the ground should begin at 0");
			for (ExtendedBlockStorage section : chunk.getBlockStorageArray()) {
				check(section == null || section.getYLocation() == 0, "nothing should be made below 0 or above");
			}
		});
	}

	private static String block(final World world, final BlockPos pos) {
		IBlockState state = world.getBlockState(pos);
		return Block.blockRegistry.getNameForObject(state.getBlock()).getResourcePath() + state.getBlock().getMetaFromState(state);
	}

	/** Blocks at both ends, and none behind them. */
	private static void checkEnds(final ClientGameTestContext context) {
		int number = 0;
		for (int y : new int[] {BOTTOM, -49, -48, -3, 256, 271, 272, TOP}) {
			BlockPos pos = new BlockPos(3, y, 20);
			int color = number++;
			check(context.computeOnServer(server -> world(server).setBlockState(pos, Blocks.wool.getStateFromMeta(color))), "there should be room at " + y);
			checkBoth(context, world -> block(world, pos), "wool" + color, "the block at " + y);
			checkBoth(context, world -> block(world, pos.up(2)) + block(world, pos.down(2)), "air0air0", "above and below it");
		}
		for (int y : new int[] {BOTTOM - 1, TOP + 1, -1000, 1000}) {
			BlockPos pos = new BlockPos(3, y, 20);
			context.runOnServer(server -> check(!world(server).setBlockState(pos, Blocks.stone.getDefaultState()), "there should be no room at " + y));
			checkBoth(context, world -> block(world, pos), "air0", "the block at " + y);
		}
		// It is that of the highest place, which is brighter than what is under the roof.
		context.runOnServer(server -> world(server).setBlockState(new BlockPos(3, 300, 26), Blocks.stone.getDefaultState()));
		checkBoth(context, world -> world.getLight(new BlockPos(3, TOP + 9, 26)), FULL_LIGHT, "the light above everything");
		// The ground is where it was.
		checkBoth(context, world -> block(world, new BlockPos(3, 0, 20)) + block(world, new BlockPos(3, 3, 20)), "bedrock0grass0", "the ground");
	}

	private static int light(final World world, final EnumSkyBlock kind, final BlockPos pos) {
		return world.getLightFor(kind, pos);
	}

	private static String sky(final World world, final BlockPos... places) {
		StringBuilder light = new StringBuilder();
		for (BlockPos pos : places) {
			light.append(light(world, EnumSkyBlock.SKY, pos)).append(' ');
		}
		return light.toString();
	}

	/** The sky shines down through a shaft, and lamps shine as everywhere. */
	private static void checkLight(final ClientGameTestContext context) {
		BlockPos shaft = ROOM;
		BlockPos ground = new BlockPos(ROOM.getX(), 0, ROOM.getZ());
		Function<World, String> look = world -> sky(world, shaft, shaft.east(), shaft.east(4), new BlockPos(shaft.getX(), BOTTOM, shaft.getZ()), ground.down());
		checkBoth(context, look, "0 0 0 0 0 ", "the sky's light below the ground");
		context.runOnServer(server -> {
			for (int y = 0; y < TestWorld.GROUND; y++) {
				world(server).setBlockToAir(ground.up(y));
			}
		});
		checkBoth(context, look, "15 14 11 15 15 ", "the sky's light below a hole");
		checkBoth(context, world -> world.getHeight(shaft).getY() + " " + world.canSeeSky(shaft) + " " + world.getPrecipitationHeight(shaft).getY(),
				BOTTOM + " true " + BOTTOM, "the end of the open column");
		context.runOnServer(server -> world(server).setBlockState(shaft, Blocks.stone.getDefaultState()));
		// Below the bottom, it is as light as at it.
		checkBoth(context, world -> sky(world, shaft.up(), shaft.down(), shaft.down(CHUNK), new BlockPos(shaft.getX(), BOTTOM - 5, shaft.getZ())), "15 11 0 0 ",
				"the sky's light above and below a block");
		checkBoth(context, world -> world.getHeight(shaft).getY() + " " + world.getPrecipitationHeight(shaft).getY() + " "
				+ world.getTopSolidOrLiquidBlock(shaft).getY(), "-39 -39 -39", "the top of the column");
		context.runOnServer(server -> world(server).setBlockToAir(shaft));
		checkBoth(context, look, "15 14 11 15 15 ", "the sky's light without the block");
		BlockPos roof = new BlockPos(shaft.getX(), 300, shaft.getZ());
		context.runOnServer(server -> {
			for (BlockPos pos : BlockPos.getAllInBox(roof.add(-1, 0, -1), roof.add(1, 0, 1))) {
				world(server).setBlockState(pos, Blocks.stone.getDefaultState());
			}
		});
		checkBoth(context, world -> sky(world, roof.up(), roof.down(), roof.down(3).east(2)) + world.getHeight(roof).getY() + " "
				+ world.canSeeSky(roof.down()) + " " + world.getPrecipitationHeight(roof).getY(), "15 13 15 301 false 301", "the light around a roof at 300");
		context.runOnServer(server -> {
			for (BlockPos pos : BlockPos.getAllInBox(roof.add(-1, 0, -1), roof.add(1, 0, 1))) {
				world(server).setBlockToAir(pos);
			}
		});
		checkBoth(context, world -> sky(world, roof.down()) + sky(world, shaft), "15 15 ", "the light without it");
		context.runOnServer(server -> {
			for (int y = 0; y < TestWorld.GROUND; y++) {
				world(server).setBlockState(ground.up(y), (y == 0 ? Blocks.bedrock : Blocks.dirt).getDefaultState());
			}
		});
		checkBoth(context, look, "0 0 0 0 0 ", "the sky's light below the closed ground");
		for (int y : new int[] {BOTTOM, -33, TOP - 1}) {
			BlockPos lamp = new BlockPos(ROOM.getX(), y, ROOM.getZ());
			context.runOnServer(server -> world(server).setBlockState(lamp, Blocks.glowstone.getDefaultState()));
			checkBoth(context, world -> light(world, EnumSkyBlock.BLOCK, lamp) + " " + light(world, EnumSkyBlock.BLOCK, lamp.up()) + " "
					+ light(world, EnumSkyBlock.BLOCK, lamp.east(3)) + " " + world.getLightFromNeighbors(lamp.north(TORCH_LIGHT)) + " "
					+ world.getLight(lamp.north(TORCH_LIGHT)), "15 14 12 " + (y == TOP - 1 ? "15 15" : "1 1"), "the light of a lamp at " + y);
			context.runOnServer(server -> world(server).setBlockToAir(lamp));
			checkBoth(context, world -> light(world, EnumSkyBlock.BLOCK, lamp) + light(world, EnumSkyBlock.BLOCK, lamp.up()), Integer.valueOf(0), "the light without it");
		}
	}

	/** So many changes at once that the server sends whole sections, with changes elsewhere in the same tick. */
	private static void checkManyChanges(final ClientGameTestContext context) {
		BlockPos from = new BlockPos(CHUNK, -36, CHUNK);
		BlockPos to = from.add(CHUNK - 1, 7, CHUNK - 1);
		BlockPos single = new BlockPos(CHUNK + 2, 290, CHUNK + 2);
		BlockPos old = new BlockPos(CHUNK + 2, 40, CHUNK + 2);
		context.runOnServer(server -> {
			for (BlockPos pos : BlockPos.getAllInBox(from, to)) {
				world(server).setBlockState(pos, Blocks.brick_block.getDefaultState());
			}
			world(server).setBlockState(single, Blocks.gold_block.getDefaultState());
			world(server).setBlockState(old, Blocks.iron_block.getDefaultState());
		});
		checkBoth(context, world -> {
			int bricks = 0;
			for (BlockPos pos : BlockPos.getAllInBox(from.down(2), to.up(2))) {
				bricks += world.getBlockState(pos).getBlock() == Blocks.brick_block ? 1 : 0;
			}
			return bricks + " " + block(world, single) + " " + block(world, old) + " " + block(world, new BlockPos(CHUNK + 2, 3, CHUNK + 2));
		}, CHUNK * CHUNK * 8 + " gold_block0 iron_block0 grass0", "many changes at once");
	}

	private static void checkEntities(final ClientGameTestContext context) {
		BlockPos floor = new BlockPos(CHUNK + 8, -29, CHUNK + 8);
		context.runOnServer(server -> {
			EntityArmorStand stand = new EntityArmorStand(world(server), floor.getX() + 0.5, floor.getY() + 1.0, floor.getZ() + 0.5);
			world(server).spawnEntityInWorld(stand);
			EntityArmorStand high = new EntityArmorStand(world(server), floor.getX() + 0.5, 310.0, floor.getZ() + 0.5);
			NBTTagCompound data = new NBTTagCompound();
			high.writeToNBT(data);
			data.setBoolean("NoGravity", true);
			high.readFromNBT(data);
			world(server).spawnEntityInWorld(high);
		});
		AxisAlignedBB low = new AxisAlignedBB(floor, floor.add(1, 3, 1));
		AxisAlignedBB high = new AxisAlignedBB(floor.getX(), 309.0, floor.getZ(), floor.getX() + 1, 312.0, floor.getZ() + 1);
		waitForAnswer(context, 20);
		checkBoth(context, world -> stands(world, low) + " " + stands(world, high), "[-28.0 in -2] [310.0 in 19]", "the entities");
		context.runOnServer(server -> {
			Entity stand = world(server).getEntitiesWithinAABB(EntityArmorStand.class, low).get(0);
			stand.setPosition(stand.posX, 20.0, stand.posZ);
			world(server).updateEntityWithOptionalForce(stand, false);
			check(world(server).getEntitiesWithinAABB(EntityArmorStand.class, low).isEmpty(), "an entity that left should not be found any more");
			stand.setPosition(stand.posX, -28.0, stand.posZ);
			world(server).updateEntityWithOptionalForce(stand, false);
			check(world(server).getEntitiesWithinAABBExcludingEntity(null, low).contains(stand), "one that came back should");
		});
		// The player stands down there, too, and only dies in the void far below.
		context.runCommand("tp @a " + (floor.getX() + 3) + " -28 " + (floor.getZ() + 3));
		context.waitFor("the player below the ground", client -> client.thePlayer.onGround && client.thePlayer.posY == -28.0);
		waitForAnswer(context, 20);
		context.runOnServer(server -> {
			check(player(server).posY == -28.0 && player(server).getHealth() == player(server).getMaxHealth(), "the player should stand below 0");
			EntityArmorStand falling = new EntityArmorStand(world(server), 0.5, BOTTOM - 63.0, 0.5);
			falling.onEntityUpdate();
			check(!falling.isDead, "nothing should die right below the lowest blocks");
			falling.setPosition(0.5, BOTTOM - 65.0, 0.5);
			falling.onEntityUpdate();
			check(falling.isDead, "but in the void");
		});
	}

	private static String stands(final World world, final AxisAlignedBB box) {
		List<EntityArmorStand> found = world.getEntitiesWithinAABB(EntityArmorStand.class, box);
		StringBuilder text = new StringBuilder("[");
		for (EntityArmorStand stand : found) {
			text.append(stand.posY).append(" in ").append(stand.chunkCoordY);
		}
		return text.append(']').toString();
	}

	/** Chunks without any air are as many bytes as there can be, and still have to fit into packets together. */
	private static void checkFullChunks(final ClientGameTestContext context) {
		ReceivedChunks received = new ReceivedChunks();
		context.runOnClient(client -> client.getNetHandler().getNetworkManager().channel().pipeline().addBefore("packet_handler", "received_chunks", received));
		context.runOnServer(server -> {
			for (int i = 0; i < FULL_CHUNKS; i++) {
				Chunk chunk = world(server).getChunkFromChunkCoords(i % 6 - 3, 3 + i / 6);
				ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
				for (int index = 0; index < sections.length; index++) {
					sections[index] = new ExtendedBlockStorage(Sections.lowest(world(server), index), true);
					for (int place = 0; place < CHUNK * CHUNK * CHUNK; place++) {
						sections[index].set(place % CHUNK, place / CHUNK % CHUNK, place / CHUNK / CHUNK, Blocks.stone.getDefaultState());
					}
				}
				player(server).loadedChunks.add(0, chunk.getChunkCoordIntPair());
			}
		});
		context.waitFor("the full chunks", client -> received.chunks.get() >= FULL_CHUNKS);
		LOGGER.info("{} full chunks came in packets of up to {} bytes", received.chunks, received.largest);
		check(received.largest.get() > LARGEST_PACKET / 2 && received.largest.get() <= LARGEST_PACKET,
				"full chunks should come in packets of up to " + LARGEST_PACKET + " bytes, not " + received.largest);
		context.runOnClient(client -> client.getNetHandler().getNetworkManager().channel().pipeline().remove(received));
	}

	/** Measures the packets with chunks, which never become bytes on their way within one game. */
	private static final class ReceivedChunks extends ChannelInboundHandlerAdapter {
		private final AtomicInteger chunks = new AtomicInteger();
		private final AtomicInteger largest = new AtomicInteger();

		@Override
		public void channelRead(final ChannelHandlerContext context, final Object message) throws Exception {
			if (message instanceof S26PacketMapChunkBulk || message instanceof S21PacketChunkData) {
				PacketBuffer bytes = new PacketBuffer(Unpooled.buffer());
				((Packet<?>) message).writePacketData(bytes);
				this.largest.accumulateAndGet(bytes.readableBytes(), Math::max);
			}
			if (message instanceof S26PacketMapChunkBulk) {
				S26PacketMapChunkBulk packet = (S26PacketMapChunkBulk) message;
				for (int i = 0; i < packet.getChunkCount(); i++) {
					this.count(packet.getChunkBytes(i));
				}
			} else if (message instanceof S21PacketChunkData) {
				this.count(((S21PacketChunkData) message).getExtractedDataBytes());
			}
			super.channelRead(context, message);
		}

		private void count(final byte[] chunk) {
			if (chunk.length > FULL_CHUNK) {
				this.chunks.incrementAndGet();
			}
		}
	}

	private static String all(final World world) {
		StringBuilder text = new StringBuilder();
		for (int y : new int[] {BOTTOM, -49, -48, -3, 256, 271, 272, TOP}) {
			text.append(block(world, new BlockPos(3, y, 20))).append(' ');
		}
		BlockPos lamp = new BlockPos(5, -50, 5);
		text.append(light(world, EnumSkyBlock.BLOCK, lamp.up(3))).append(' ').append(sky(world, new BlockPos(3, 318, 20), new BlockPos(3, 273, 20)));
		text.append(world.getHeight(new BlockPos(3, 0, 20)).getY()).append(' ').append(world.getHeight(new BlockPos(9, 0, 1)).getY());
		for (int y : SIGNS) {
			TileEntity sign = world.getTileEntity(new BlockPos(6, y, 6));
			IChatComponent written = sign instanceof TileEntitySign ? ((TileEntitySign) sign).signText[0] : null;
			text.append(", ").append(written == null ? "nothing" : written.getUnformattedText());
		}
		return text.toString();
	}

	/** What is down there and up there is still there after saving and loading. What 1.8.9 reads has nothing that it can not read. */
	private static void checkSaved(final ClientGameTestContext context) {
		BlockPos chest = new BlockPos(5, -20, 6);
		context.runOnServer(server -> {
			world(server).setBlockState(new BlockPos(5, -50, 5), Blocks.glowstone.getDefaultState());
			world(server).setBlockState(chest, Blocks.chest.getDefaultState());
			((TileEntityChest) world(server).getTileEntity(chest)).setInventorySlotContents(4, new ItemStack(Items.diamond, 5));
			for (int y : SIGNS) {
				BlockPos sign = new BlockPos(6, y, 6);
				world(server).setBlockState(sign, Blocks.standing_sign.getDefaultState());
				((TileEntitySign) world(server).getTileEntity(sign)).signText[0] = new ChatComponentText("sign at " + y);
				world(server).markBlockForUpdate(sign);
			}
			// An open column all the way down.
			for (int y = 0; y < TestWorld.GROUND; y++) {
				world(server).setBlockToAir(new BlockPos(9, y, 1));
			}
		});
		String expected = "wool0 wool1 wool2 wool3 wool4 wool5 wool6 wool7 12 14 14 320 -64, sign at -45, sign at 5, sign at 290";
		checkBoth(context, VersionExtraHeightGameTest::all, expected, "everything before saving");
		context.runOnServer(server -> checkData(server));
		context.leaveWorld();
		context.reopenWorld();
		TestWorld.moveToOrigin(context);
		checkBoth(context, VersionExtraHeightGameTest::all, expected, "everything after loading");
		context.runOnServer(server -> {
			ItemStack stack = ((TileEntityChest) world(server).getTileEntity(chest)).getStackInSlot(4);
			check(stack != null && stack.getItem() == Items.diamond && stack.stackSize == 5, "the chest should have kept its content, not " + stack);
		});
		BlockPos floor = new BlockPos(CHUNK + 8, -29, CHUNK + 8);
		checkBoth(context, world -> stands(world, new AxisAlignedBB(floor, floor.add(1, 3, 1))), "[-28.0 in -2]", "the entity after loading");
		checkBoth(context, world -> sky(world, ROOM, new BlockPos(9, -30, 1), new BlockPos(9, BOTTOM, 1), new BlockPos(10, -30, 1)), "7 15 15 14 ",
				"the sky's light after loading");
	}

	private static void checkData(final MinecraftServer server) {
		WorldServer world = world(server);
		NBTTagCompound data = new NBTTagCompound();
		Internals.call(Internals.method(AnvilChunkLoader.class, "writeChunkToNBT", Chunk.class, World.class, NBTTagCompound.class),
				new AnvilChunkLoader(world.getSaveHandler().getWorldDirectory()), world.getChunkFromChunkCoords(0, 0), world, data);
		TreeSet<Integer> known = sections(data);
		TreeSet<Integer> own = sections(data.getCompoundTag(VersionExtraMod.MOD_ID));
		int lowest = Integer.MAX_VALUE;
		int highest = Integer.MIN_VALUE;
		for (int height : data.getIntArray("HeightMap")) {
			lowest = Math.min(lowest, height);
			highest = Math.max(highest, height);
		}
		LOGGER.info("The data has the sections {} and its own {}, heights from {} to {}", known, own, lowest, highest);
		check(known.first() == 0 && known.last() < SECTIONS_BEFORE && lowest == 0 && highest <= 4, "1.8.9 should only find what it knows, not " + known);
		check(own.containsAll(Arrays.asList(-4, -3, -2, -1)) && own.subSet(0, SECTIONS_BEFORE).isEmpty(), "and the rest should be apart, not " + own);
	}

	private static TreeSet<Integer> sections(final NBTTagCompound data) {
		TreeSet<Integer> numbers = new TreeSet<>();
		NBTTagList sections = data.getTagList("Sections", COMPOUND);
		for (int i = 0; i < sections.tagCount(); i++) {
			numbers.add((int) sections.getCompoundTagAt(i).getByte("Y"));
		}
		return numbers;
	}
}
