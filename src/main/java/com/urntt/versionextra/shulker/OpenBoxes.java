package com.urntt.versionextra.shulker;

import com.google.common.collect.MapMaker;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/**
 * The shulker boxes that are open. 1.8.9 only looks at a block's shape when something is in its place or right above it, so
 * without these, one could walk through a lid that goes to the side or down.
 */
public final class OpenBoxes {
	private static final Map<World, Set<TileEntityShulkerBox>> ALL = new MapMaker().weakKeys().makeMap();

	private OpenBoxes() {
	}

	/** Called in every tick of {@code box}. */
	static void update(final TileEntityShulkerBox box) {
		Set<TileEntityShulkerBox> open = ALL.get(box.getWorld());
		if (!box.isClosed()) {
			if (open == null) {
				ALL.putIfAbsent(box.getWorld(), Collections.newSetFromMap(new ConcurrentHashMap<>()));
				open = ALL.get(box.getWorld());
			}
			open.add(box);
		} else if (open != null) {
			open.remove(box);
		}
	}

	/** Adds the lids that reach into {@code space} to {@code boxes}, which has everything else that is solid there. */
	public static void add(final World world, final AxisAlignedBB space, final List<AxisAlignedBB> boxes) {
		Set<TileEntityShulkerBox> open = ALL.get(world);
		if (open == null || open.isEmpty()) {
			return;
		}
		open.removeIf(box -> box.isInvalid() || !world.isBlockLoaded(box.getPos()) || world.getTileEntity(box.getPos()) != box);
		for (TileEntityShulkerBox box : open) {
			AxisAlignedBB shape = box.space();
			if (shape != null && shape.intersectsWith(space) && !isFound(box, space)) {
				boxes.add(shape);
			}
		}
	}

	/** Whether the game itself looks at the block of {@code box} when it searches {@code space}. */
	private static boolean isFound(final TileEntityShulkerBox box, final AxisAlignedBB space) {
		AxisAlignedBB block = new AxisAlignedBB(box.getPos(), box.getPos().offset(EnumFacing.UP).add(1, 0, 1));
		return space.maxX >= block.minX && space.minX < block.maxX && space.maxZ >= block.minZ && space.minZ < block.maxZ
				&& space.maxY >= block.minY && space.minY < block.maxY + 1.0;
	}
}
