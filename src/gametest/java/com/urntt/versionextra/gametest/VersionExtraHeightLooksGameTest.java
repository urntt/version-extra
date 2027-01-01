package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.waitForAnswer;
import static com.urntt.versionextra.gametest.TestWorld.world;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.TreeSet;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.ViewFrustum;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.BlockPos;
import net.minecraft.world.ChunkCache;

/** Checks that what is below 0 and above 255 is drawn, lit, and foggy like everything else. */
final class VersionExtraHeightLooksGameTest implements ClientGameTest {
	private static final int BOTTOM = -64;
	private static final int TOP = 319;
	private static final BlockPos ROOM = new BlockPos(0, -40, 0);
	private static final int REACH = 6;
	private static final int CEILING = 6;
	/** How red a wall is at least in the dimmest light. */
	private static final int LEAST_RED = 15;
	private static final int BLOCK_LIGHT_SHIFT = 4;
	private static final int SKY_LIGHT_SHIFT = 20;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnClient(client -> client.gameSettings.hideGUI = true);
		checkSections(context);
		checkUpdates(context);
		context.runCommand("gamemode 3 @a");
		checkRoom(context, ROOM, "low");
		checkRoom(context, new BlockPos(0, 290, 0), "high");
		checkOutside(context);
		checkLight(context);
		checkBorder(context);
		checkFog(context);
		checkSky(context);
		context.runOnClient(client -> client.gameSettings.hideGUI = false);
		context.leaveWorld();
	}

	private static ViewFrustum frustum(final Minecraft client) {
		return (ViewFrustum) Internals.get(client.renderGlobal, RenderGlobal.class, "viewFrustum");
	}

	/** Each height has a place of its own among what is drawn. */
	private static void checkSections(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			TreeSet<Integer> heights = new TreeSet<>();
			for (RenderChunk chunk : frustum(client).renderChunks) {
				heights.add(chunk.getPosition().getY());
			}
			LOGGER.info("Sections that can be drawn: {}", heights);
			check(heights.size() == 24 && heights.first() == BOTTOM && heights.last() == TOP - 15, "all sections should be drawn, not " + heights);
			for (int y : new int[] {BOTTOM, -1, 0, 100, 255, 256, TOP}) {
				BlockPos section = section(client, new BlockPos(3, y, 3));
				check(section.getY() == (y & -16) && section.getX() == 0 && section.getZ() == 0, "the height " + y + " should be in its section, not " + section);
			}
			for (int y : new int[] {BOTTOM - 1, TOP + 1}) {
				check(Internals.call(Internals.method(ViewFrustum.class, "getRenderChunk", BlockPos.class), frustum(client), new BlockPos(3, y, 3)) == null,
						"there should be no section at " + y);
			}
		});
	}

	private static BlockPos section(final Minecraft client, final BlockPos pos) {
		return chunk(client, pos).getPosition();
	}

	private static RenderChunk chunk(final Minecraft client, final BlockPos pos) {
		return (RenderChunk) Internals.call(Internals.method(ViewFrustum.class, "getRenderChunk", BlockPos.class), frustum(client), pos);
	}

	/** Who wants a whole column to be drawn anew gives 1.8.9's heights. */
	private static void checkUpdates(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			BlockPos[] places = {new BlockPos(3, BOTTOM, 3), new BlockPos(3, 100, 3), new BlockPos(3, TOP, 3)};
			for (BlockPos pos : places) {
				chunk(client, pos).setNeedsUpdate(false);
			}
			client.theWorld.markBlockRangeForRenderUpdate(1, 0, 1, 14, 256, 14);
			for (BlockPos pos : places) {
				check(chunk(client, pos).isNeedsUpdate(), "the section at " + pos.getY() + " should be drawn anew");
			}
		});
	}

	/** Builds a room with a lamp, a red wall, and someone in it, and looks at them. */
	private static void checkRoom(final ClientGameTestContext context, final BlockPos center, final String name) {
		context.runOnServer(server -> {
			for (BlockPos pos : BlockPos.getAllInBox(center.add(-REACH, 0, -REACH), center.add(REACH, CEILING, REACH))) {
				BlockPos from = pos.subtract(center);
				boolean isSide = Math.abs(from.getX()) == REACH || Math.abs(from.getZ()) == REACH || from.getY() == 0 || from.getY() == CEILING;
				if (isSide) {
					world(server).setBlockState(pos, from.getZ() == REACH ? Blocks.wool.getStateFromMeta(EnumDyeColor.RED.getMetadata())
							: Blocks.stone.getDefaultState());
				}
			}
			world(server).setBlockState(center.add(0, CEILING - 1, 0), Blocks.glowstone.getDefaultState());
			world(server).spawnEntityInWorld(new EntityArmorStand(world(server), center.getX() + 2.5, center.getY() + 1.0, center.getZ() + 3.5));
		});
		context.runCommand("tp @a 0.5 " + (center.getY() + 1.5) + " " + (center.getZ() - 3.5) + " 0 0");
		context.waitFor("the player in the room", client -> Math.abs(client.thePlayer.posY - center.getY() - 1.5) < 0.1);
		waitForAnswer(context, 20);
		context.waitForFrames(20);
		File screenshot = context.takeScreenshot("version-extra-height-" + name);
		int[] seen = context.computeOnClient(client -> new int[] {drawnSections(client, center.getY() & -16),
				(int) Internals.get(client.renderGlobal, RenderGlobal.class, "countEntitiesRendered")});
		int red = redPart(screenshot);
		LOGGER.info("In the {} room, {} sections of its height and {} entities are drawn, and {}% of the middle is red", name, seen[0], seen[1], red);
		check(seen[0] > 0 && red > 80, "the room at " + center.getY() + " should be seen, not only " + red + "% of it");
		check(seen[1] == 1, "and who is in it, not " + seen[1]);
	}

	private static int drawnSections(final Minecraft client, final int height) {
		int count = 0;
		for (Object info : (List<?>) Internals.get(client.renderGlobal, RenderGlobal.class, "renderInfos")) {
			RenderChunk chunk = (RenderChunk) Internals.get(info, info.getClass(), "renderChunk");
			count += chunk.getPosition().getY() == height && !chunk.getCompiledChunk().isEmpty() ? 1 : 0;
		}
		return count;
	}

	/** How many percent of a square in the middle of the picture are red. */
	private static int redPart(final File screenshot) {
		try {
			BufferedImage image = ImageIO.read(screenshot);
			int red = 0;
			int size = 100;
			for (int i = 0; i < size * size; i++) {
				int color = image.getRGB(image.getWidth() / 2 - size / 2 + i % size, image.getHeight() / 2 - size / 2 + i / size);
				red += (color >> 16 & 255) > 2 * (color >> 8 & 255) && (color >> 16 & 255) > LEAST_RED ? 1 : 0;
			}
			return red * 100 / (size * size);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** From outside the world, one sees its lowest and highest blocks. */
	private static void checkOutside(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			for (int y : new int[] {BOTTOM, TOP}) {
				for (BlockPos pos : BlockPos.getAllInBox(new BlockPos(-20, y, -20), new BlockPos(-10, y, -10))) {
					world(server).setBlockState(pos, Blocks.wool.getStateFromMeta(EnumDyeColor.RED.getMetadata()));
				}
			}
		});
		for (int y : new int[] {BOTTOM - 8, TOP + 8}) {
			context.runCommand("tp @a -14.5 " + y + " -14.5 0 " + (y < 0 ? -90 : 90));
			context.waitFor("the player outside", client -> Math.abs(client.thePlayer.posY - y) < 0.1);
			waitForAnswer(context, 10);
			context.waitForFrames(20);
			int height = (y < 0 ? BOTTOM : TOP) & -16;
			int red = redPart(context.takeScreenshot("version-extra-height-from-" + y));
			int count = context.computeOnClient(client -> drawnSections(client, height));
			LOGGER.info("From {}, {}% of the middle is red, and {} sections at {} are drawn", y, red, count, height);
			check(red > 95 && count > 0, "one should see the world from " + y + ", not only " + red + "% of it");
		}
	}

	private static void checkLight(final ClientGameTestContext context) {
		context.runOnServer(server -> world(server).setBlockState(new BlockPos(20, BOTTOM, 22), Blocks.glowstone.getDefaultState()));
		waitForAnswer(context, 4);
		context.runOnClient(client -> {
			WorldClient world = client.theWorld;
			ChunkCache cache = new ChunkCache(world, new BlockPos(-32, BOTTOM - 16, -32), new BlockPos(32, TOP + 16, 32), 0);
			StringBuilder light = new StringBuilder();
			for (BlockPos pos : new BlockPos[] {ROOM.up(CEILING - 2), ROOM.up(CEILING - 3), ROOM.add(20, 0, 20), new BlockPos(20, BOTTOM, 20), new BlockPos(20, 300, 20),
					new BlockPos(20, BOTTOM - 5, 20), new BlockPos(20, TOP + 5, 20)}) {
				int inWorld = world.getCombinedLight(pos, 0);
				int inCache = cache.getCombinedLight(pos, 0);
				light.append(inWorld >> BLOCK_LIGHT_SHIFT & 15).append('/').append(inWorld >> SKY_LIGHT_SHIFT).append(' ');
				if (pos.getY() >= BOTTOM && pos.getY() <= TOP) {
					check(inWorld == inCache, "blocks and entities should be equally light at " + pos + ", not " + inCache + " and " + inWorld);
				}
			}
			LOGGER.info("The light of the lamp and the sky: {}", light);
			check(light.toString().equals("14/0 13/0 0/0 13/0 0/15 13/0 0/15 "), "it should be dark below the ground and light above it, not " + light);
		});
	}

	private static void checkBorder(final ClientGameTestContext context) {
		context.runCommand("worldborder set 60");
		waitForAnswer(context, 4);
		context.runOnClient(client -> {
			List<DrawnVertices.Vertex> vertices = DrawnVertices.of(() -> client.renderGlobal.renderWorldBorder(client.getRenderViewEntity(), 1.0F));
			double eye = client.getRenderViewEntity().posY;
			float from = Float.MAX_VALUE;
			float to = -Float.MAX_VALUE;
			float patternFrom = Float.MAX_VALUE;
			float patternTo = -Float.MAX_VALUE;
			for (DrawnVertices.Vertex vertex : vertices) {
				from = Math.min(from, vertex.y);
				to = Math.max(to, vertex.y);
				patternFrom = Math.min(patternFrom, vertex.v);
				patternTo = Math.max(patternTo, vertex.v);
			}
			LOGGER.info("The border goes from {} to {} with a pattern {} high, seen from {}", from, to, patternTo - patternFrom, eye);
			check(!vertices.isEmpty() && to - from == TOP + 1 - BOTTOM, "the border should be as high as the world, not " + (to - from));
			check(Math.abs(patternTo - patternFrom - (TOP + 1 - BOTTOM) / 2.0F) < 0.01F, "and its pattern not be stretched");
		});
		context.runCommand("worldborder set 60000000");
	}

	private static void checkFog(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			Entity viewer = client.getRenderViewEntity();
			double before = viewer.posY;
			float high = fog(client, viewer, 10.0);
			float low = fog(client, viewer, BOTTOM + 10.0);
			float bottom = fog(client, viewer, BOTTOM + 0.5);
			viewer.posY = before;
			viewer.lastTickPosY = before;
			LOGGER.info("The fog is as bright as {} at 10, {} near the bottom, and {} at it", high, low, bottom);
			check(high > 0.3F && low == high, "the fog should not be darker below 0");
			check(Math.abs(bottom - high / 4) < 0.01F, "but at the bottom");
		});
	}

	/** Where there is nothing to see below 0, one sees the fog, and not black. */
	private static void checkSky(final ClientGameTestContext context) {
		for (int pitch : new int[] {10, 45, 90}) {
			context.runCommand("tp @a 200.5 -20 200.5 0 " + pitch);
			context.waitFor("the player below the world", client -> Math.abs(client.thePlayer.posY + 20.0) < 0.1 && client.thePlayer.posX > 200.0);
			waitForAnswer(context, 10);
			context.waitForFrames(5);
			int seen = colorInMiddle(context.takeScreenshot("version-extra-height-sky-" + pitch));
			int fog = context.computeOnClient(VersionExtraHeightLooksGameTest::fogColor);
			LOGGER.info("Looking down by {} degrees at -20, one sees the color {}, with fog of the color {}", pitch, Integer.toHexString(seen),
					Integer.toHexString(fog));
			check((fog & 255) > 100 && isClose(seen, fog), "one should see the fog and not the color " + Integer.toHexString(seen));
		}
	}

	static int fogColor(final Minecraft client) {
		return color(client, "fogColorRed") << 16 | color(client, "fogColorGreen") << 8 | color(client, "fogColorBlue");
	}

	private static int color(final Minecraft client, final String part) {
		return Math.round((float) Internals.get(client.entityRenderer, EntityRenderer.class, part) * 255.0F);
	}

	static int colorInMiddle(final File screenshot) {
		try {
			BufferedImage image = ImageIO.read(screenshot);
			return image.getRGB(image.getWidth() / 2, image.getHeight() / 2) & 0xFFFFFF;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	static boolean isClose(final int first, final int second) {
		return Math.abs((first >> 16) - (second >> 16)) <= 2 && Math.abs((first >> 8 & 255) - (second >> 8 & 255)) <= 2
				&& Math.abs((first & 255) - (second & 255)) <= 2;
	}

	private static float fog(final Minecraft client, final Entity viewer, final double height) {
		viewer.posY = height;
		viewer.lastTickPosY = height;
		Internals.call(Internals.method(EntityRenderer.class, "updateFogColor", float.class), client.entityRenderer, 1.0F);
		return (float) Internals.get(client.entityRenderer, EntityRenderer.class, "fogColorBlue");
	}
}
