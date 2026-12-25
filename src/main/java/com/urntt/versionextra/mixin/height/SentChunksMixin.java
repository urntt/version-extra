package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import com.urntt.versionextra.height.Sections;
import java.util.List;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** What players get of the chunks around them. */
@Mixin(EntityPlayerMP.class)
public abstract class SentChunksMixin {
	/** How many chunks the game sends at once. */
	@Unique
	private static final int versionextra$CHUNKS = 10;
	/** How many sections these had before. Many more would not fit into a packet. */
	@Unique
	private static final int versionextra$SECTIONS = 160;

	@Redirect(method = "onUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldServer;getTileEntitiesIn(IIIIII)Ljava/util/List;"))
	private List<TileEntity> versionextra$allTileEntities(final WorldServer world, final int minX, final int minY, final int minZ, final int maxX,
			final int maxY, final int maxZ) {
		return world.getTileEntitiesIn(minX, Heights.bottom(world), minZ, maxX, Heights.top(world), maxZ);
	}

	@Redirect(method = "onUpdate", at = @At(value = "INVOKE", ordinal = 1, target = "Ljava/util/List;size()I", remap = false))
	private int versionextra$countChunks(final List<Chunk> chunks) {
		int free = versionextra$SECTIONS;
		for (Chunk chunk : chunks) {
			free -= Sections.countFilled(chunk);
		}
		return chunks.isEmpty() || free >= Sections.count(chunks.get(0).getWorld()) ? chunks.size() : versionextra$CHUNKS;
	}
}
