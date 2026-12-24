package com.urntt.versionextra.client.shield;

import com.google.common.primitives.Ints;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.vecmath.Matrix4f;
import javax.vecmath.Point3f;
import javax.vecmath.Vector3f;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.model.IColoredBakedQuad;

/**
 * The shield's two boxes ({@code ShieldModel}). An entity's model has the texture's parts of a box side by side: first the
 * lower and the upper side, and below them the four around it. Here y points up and z to the front of the shield.
 */
final class ShieldShape {
	private static final float PIXEL = 1.0F / 16.0F;
	/** How wide and high the texture is. */
	private static final float TEXTURE_SIZE = 64.0F;
	/** The range of a sprite's own coordinates. */
	private static final float SPRITE_SIZE = 16.0F;
	private static final int NORMAL_LENGTH = 127;
	private static final int BYTE = 0xFF;

	private static final List<Side> PLATE = box(-6, -11, -2, 12, 22, 1, 0, 0);
	private static final List<Side> HANDLE = box(-1, -3, -1, 2, 6, 6, 26, 0);
	private static final List<Side> WHOLE = new ArrayList<>(PLATE);

	static {
		WHOLE.addAll(HANDLE);
	}

	private ShieldShape() {
	}

	/** Plate and handle, in the colors of the texture. */
	static List<BakedQuad> whole(final TextureAtlasSprite texture) {
		return bake(WHOLE, texture, normal -> 1.0F, 0xFFFFFF, false);
	}

	/** The same, darker by how each side faces the light. */
	static List<BakedQuad> whole(final TextureAtlasSprite texture, final Function<Vector3f, Float> light) {
		return bake(WHOLE, texture, light, 0xFFFFFF, true);
	}

	/** The plate once more in {@code color}, for a texture that covers a part of it. */
	static List<BakedQuad> plate(final TextureAtlasSprite texture, final Function<Vector3f, Float> light, final int color) {
		return bake(PLATE, texture, light, color, true);
	}

	/** The height of the lowest point after {@code transform}. */
	static float lowest(final Matrix4f transform) {
		float lowest = Float.MAX_VALUE;
		for (Side side : WHOLE) {
			for (Point3f corner : side.corners) {
				Point3f moved = new Point3f(corner);
				transform.transform(moved);
				lowest = Math.min(lowest, moved.y);
			}
		}
		return lowest;
	}

	private static List<BakedQuad> bake(final List<Side> sides, final TextureAtlasSprite texture, final Function<Vector3f, Float> light,
			final int color, final boolean isColored) {
		List<BakedQuad> quads = new ArrayList<>();
		for (Side side : sides) {
			int[] data = side.bake(texture, shade(color, light.apply(side.normal())));
			quads.add(isColored ? new IColoredBakedQuad.ColoredBakedQuad(data, -1, side.facing) : new BakedQuad(data, -1, side.facing));
		}
		return quads;
	}

	/** Turns a color with red in the highest byte into one with red in the lowest, as vertices have it. */
	private static int shade(final int color, final float light) {
		int red = (int) ((color >> 16 & BYTE) * light);
		int green = (int) ((color >> 8 & BYTE) * light);
		int blue = (int) ((color & BYTE) * light);
		return BYTE << 24 | blue << 16 | green << 8 | red;
	}

	private static List<Side> box(final int x, final int y, final int z, final int width, final int height, final int depth, final int u,
			final int v) {
		int toX = x + width;
		int toY = y + height;
		int toZ = z + depth;
		int below = v + depth;
		int[] columns = {u, u + depth, u + depth + width, u + depth + width + depth, u + depth + width + depth + width};
		List<Side> sides = new ArrayList<>();
		sides.add(new Side(EnumFacing.EAST, new int[][] {{toX, y, toZ}, {toX, y, z}, {toX, toY, z}, {toX, toY, toZ}},
				columns[2], below, columns[3], below + height));
		sides.add(new Side(EnumFacing.WEST, new int[][] {{x, y, z}, {x, y, toZ}, {x, toY, toZ}, {x, toY, z}},
				columns[0], below, columns[1], below + height));
		// The model's y points down.
		sides.add(new Side(EnumFacing.UP, new int[][] {{toX, y, toZ}, {x, y, toZ}, {x, y, z}, {toX, y, z}},
				columns[1], v, columns[2], below));
		sides.add(new Side(EnumFacing.DOWN, new int[][] {{toX, toY, z}, {x, toY, z}, {x, toY, toZ}, {toX, toY, toZ}},
				columns[2], below, columns[2] + width, v));
		// And its z to the back.
		sides.add(new Side(EnumFacing.SOUTH, new int[][] {{toX, y, z}, {x, y, z}, {x, toY, z}, {toX, toY, z}},
				columns[1], below, columns[2], below + height));
		sides.add(new Side(EnumFacing.NORTH, new int[][] {{x, y, toZ}, {toX, y, toZ}, {toX, toY, toZ}, {x, toY, toZ}},
				columns[3], below, columns[4], below + height));
		return sides;
	}

	/** One side of a box. */
	private static final class Side {
		private final EnumFacing facing;
		private final Point3f[] corners;
		/** Where each corner is in the texture, in pixels. */
		private final float[][] places;

		/** Takes the corners in the model's own coordinates; the first one is at ({@code toU}, {@code v}) in the texture. */
		private Side(final EnumFacing facing, final int[][] corners, final int u, final int v, final int toU, final int toV) {
			this.facing = facing;
			this.corners = new Point3f[corners.length];
			for (int index = 0; index < corners.length; index++) {
				this.corners[index] = new Point3f(corners[index][0] * PIXEL, -corners[index][1] * PIXEL, -corners[index][2] * PIXEL);
			}
			this.places = new float[][] {{toU, v}, {u, v}, {u, toV}, {toU, toV}};
		}

		private Vector3f normal() {
			return new Vector3f(this.facing.getFrontOffsetX(), this.facing.getFrontOffsetY(), this.facing.getFrontOffsetZ());
		}

		/** Vertices of a place, a color, a place in the texture, and a normal. */
		private int[] bake(final TextureAtlasSprite texture, final int color) {
			int normal = (this.facing.getFrontOffsetX() * NORMAL_LENGTH & BYTE) | (this.facing.getFrontOffsetY() * NORMAL_LENGTH & BYTE) << 8
					| (this.facing.getFrontOffsetZ() * NORMAL_LENGTH & BYTE) << 16;
			List<Integer> data = new ArrayList<>();
			for (int index = 0; index < this.corners.length; index++) {
				Point3f corner = this.corners[index];
				data.add(Float.floatToRawIntBits(corner.x));
				data.add(Float.floatToRawIntBits(corner.y));
				data.add(Float.floatToRawIntBits(corner.z));
				data.add(color);
				data.add(Float.floatToRawIntBits(texture.getInterpolatedU(this.places[index][0] / TEXTURE_SIZE * SPRITE_SIZE)));
				data.add(Float.floatToRawIntBits(texture.getInterpolatedV(this.places[index][1] / TEXTURE_SIZE * SPRITE_SIZE)));
				data.add(normal);
			}
			return Ints.toArray(data);
		}
	}
}
