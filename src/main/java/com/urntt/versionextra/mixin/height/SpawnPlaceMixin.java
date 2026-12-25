package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.HeightRange;
import com.urntt.versionextra.height.Sections;
import java.util.Random;
import net.minecraft.util.BlockPos;
import net.minecraft.world.SpawnerAnimals;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets mobs also spawn below 0 where someone built something. Elsewhere, there would only be fewer of them above. */
@Mixin(SpawnerAnimals.class)
public abstract class SpawnPlaceMixin {
	/** Where a column is open all the way down, 1.8.9 only looks near 0. */
	@Redirect(method = "getRandomChunkPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/chunk/Chunk;getHeight(Lnet/minecraft/util/BlockPos;)I"))
	private static int versionextra$chooseUpTo(final Chunk chunk, final BlockPos column) {
		return Math.max(chunk.getHeight(column), HeightRange.OLD.bottom());
	}

	@Redirect(method = "getRandomChunkPosition", at = @At(value = "INVOKE", ordinal = 2, target = "Ljava/util/Random;nextInt(I)I", remap = false))
	private static int versionextra$chooseHeight(final Random random, final int count, final World world, final int x, final int z) {
		int lowest = Sections.lowestFilled(world.getChunkFromChunkCoords(x, z));
		return lowest + random.nextInt(count - lowest);
	}
}
