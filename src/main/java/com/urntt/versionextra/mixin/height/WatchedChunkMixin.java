package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.HeightRange;
import com.urntt.versionextra.height.Sections;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.block.state.IBlockState;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S21PacketChunkData;
import net.minecraft.network.play.server.S23PacketBlockChange;
import net.minecraft.server.management.PlayerManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeModContainer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells players of changed blocks at the new heights. The game remembers changes with 8 bits for the height, so these
 * are kept apart and sent on their own.
 */
@Mixin(targets = "net.minecraft.server.management.PlayerManager$PlayerInstance")
public abstract class WatchedChunkMixin {
	@Shadow
	@Final
	private ChunkCoordIntPair chunkCoords;
	@Shadow
	private int numBlocksToUpdate;

	@Unique
	private PlayerManager versionextra$manager;
	@Unique
	private final Set<BlockPos> versionextra$changed = new LinkedHashSet<>();

	@Shadow
	public abstract void sendToAllPlayersWatchingChunk(Packet<?> packet);

	@Shadow
	private void sendTileToAllPlayersWatchingChunk(final TileEntity entity) {
		throw new AssertionError();
	}

	@Inject(method = "<init>", at = @At("RETURN"))
	private void versionextra$rememberManager(final PlayerManager manager, final int x, final int z, final CallbackInfo ci) {
		this.versionextra$manager = manager;
	}

	@Inject(method = "flagChunkForUpdate", at = @At("HEAD"), cancellable = true)
	private void versionextra$remember(final int x, final int y, final int z, final CallbackInfo ci) {
		if (y >= HeightRange.OLD.bottom() && y < HeightRange.OLD.top()) {
			return;
		}
		if (this.versionextra$changed.isEmpty() && this.numBlocksToUpdate == 0) {
			((PlayerManagerAccessor) this.versionextra$manager).versionextra$changedChunks().add(this);
		}
		this.versionextra$changed.add(new BlockPos((this.chunkCoords.chunkXPos << Sections.BITS) + x, y, (this.chunkCoords.chunkZPos << Sections.BITS) + z));
		ci.cancel();
	}

	@Inject(method = "onUpdate", at = @At("HEAD"))
	private void versionextra$send(final CallbackInfo ci) {
		if (this.versionextra$changed.isEmpty()) {
			return;
		}
		WorldServer world = this.versionextra$manager.getWorldServer();
		if (this.versionextra$changed.size() < ForgeModContainer.clumpingThreshold) {
			this.versionextra$changed.forEach(pos -> this.sendToAllPlayersWatchingChunk(new S23PacketBlockChange(world, pos)));
		} else {
			int sections = 0;
			for (BlockPos pos : this.versionextra$changed) {
				sections |= 1 << Sections.index(world, pos.getY() >> Sections.BITS);
			}
			this.sendToAllPlayersWatchingChunk(new S21PacketChunkData(
					world.getChunkFromChunkCoords(this.chunkCoords.chunkXPos, this.chunkCoords.chunkZPos), false, sections));
		}
		for (BlockPos pos : this.versionextra$changed) {
			IBlockState state = world.getBlockState(pos);
			if (state.getBlock().hasTileEntity(state)) {
				this.sendTileToAllPlayersWatchingChunk(world.getTileEntity(pos));
			}
		}
		this.versionextra$changed.clear();
	}
}
