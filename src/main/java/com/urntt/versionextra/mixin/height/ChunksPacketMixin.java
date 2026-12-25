package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.ChunkBytes;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S21PacketChunkData;
import net.minecraft.network.play.server.S26PacketMapChunkBulk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sends several chunks at once with all of their sections. */
@Mixin(S26PacketMapChunkBulk.class)
public abstract class ChunksPacketMixin {
	@Shadow
	private int[] xPositions;
	@Shadow
	private int[] zPositions;
	@Shadow
	private S21PacketChunkData.Extracted[] chunksData;
	@Shadow
	private boolean isOverworld;

	@Inject(method = "writePacketData", at = @At("HEAD"), cancellable = true)
	private void versionextra$write(final PacketBuffer buffer, final CallbackInfo ci) {
		boolean needsMore = false;
		for (S21PacketChunkData.Extracted chunk : this.chunksData) {
			needsMore |= ChunkBytes.needsMore(chunk.dataSize);
		}
		if (!needsMore) {
			return;
		}
		ChunkBytes.writeFlag(buffer, this.isOverworld);
		buffer.writeVarIntToBuffer(this.chunksData.length);
		for (int i = 0; i < this.chunksData.length; i++) {
			buffer.writeInt(this.xPositions[i]);
			buffer.writeInt(this.zPositions[i]);
			buffer.writeInt(this.chunksData[i].dataSize);
			buffer.writeByteArray(this.chunksData[i].data);
		}
		ci.cancel();
	}

	@Inject(method = "readPacketData", at = @At("HEAD"), cancellable = true)
	private void versionextra$read(final PacketBuffer buffer, final CallbackInfo ci) {
		if (!ChunkBytes.hasMore(buffer, 0)) {
			return;
		}
		this.isOverworld = ChunkBytes.readFlag(buffer);
		int count = buffer.readVarIntFromBuffer();
		this.xPositions = new int[count];
		this.zPositions = new int[count];
		this.chunksData = new S21PacketChunkData.Extracted[count];
		for (int i = 0; i < count; i++) {
			this.xPositions[i] = buffer.readInt();
			this.zPositions[i] = buffer.readInt();
			this.chunksData[i] = new S21PacketChunkData.Extracted();
			this.chunksData[i].dataSize = buffer.readInt();
			this.chunksData[i].data = buffer.readByteArray();
		}
		ci.cancel();
	}
}
