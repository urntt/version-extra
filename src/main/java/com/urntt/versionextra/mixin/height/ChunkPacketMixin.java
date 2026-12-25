package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.ChunkBytes;
import com.urntt.versionextra.height.Sections;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S21PacketChunkData;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sends a chunk with all of its sections. */
@Mixin(S21PacketChunkData.class)
public abstract class ChunkPacketMixin {
	/** What the game asks for when it wants all sections. */
	@Unique
	private static final int versionextra$ALL_OLD = 65535;
	@Unique
	private static final int versionextra$ALL = -1;
	/** The bytes of the chunk's place. */
	@Unique
	private static final int versionextra$PLACE = 8;

	@Shadow
	private int chunkX;
	@Shadow
	private int chunkZ;
	@Shadow
	private S21PacketChunkData.Extracted extractedData;
	@Shadow
	private boolean field_149279_g;

	@ModifyVariable(method = "getExtractedData", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private static int versionextra$takeAll(final int sections) {
		return sections == versionextra$ALL_OLD ? versionextra$ALL : sections;
	}

	/** Players would see the light of what is near in no other way than from the section itself. */
	@Redirect(method = "getExtractedData", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/chunk/storage/ExtendedBlockStorage;isEmpty()Z"))
	private static boolean versionextra$isNeedless(final ExtendedBlockStorage section, final Chunk chunk, final boolean isWhole, final boolean hasSky,
			final int sections) {
		return section.isEmpty() && !Sections.hasOwnLight(chunk, section);
	}

	@Inject(method = "writePacketData", at = @At("HEAD"), cancellable = true)
	private void versionextra$write(final PacketBuffer buffer, final CallbackInfo ci) {
		if (ChunkBytes.needsMore(this.extractedData.dataSize)) {
			buffer.writeInt(this.chunkX);
			buffer.writeInt(this.chunkZ);
			ChunkBytes.writeFlag(buffer, this.field_149279_g);
			buffer.writeInt(this.extractedData.dataSize);
			buffer.writeByteArray(this.extractedData.data);
			ci.cancel();
		}
	}

	@Inject(method = "readPacketData", at = @At("HEAD"), cancellable = true)
	private void versionextra$read(final PacketBuffer buffer, final CallbackInfo ci) {
		if (ChunkBytes.hasMore(buffer, versionextra$PLACE)) {
			this.chunkX = buffer.readInt();
			this.chunkZ = buffer.readInt();
			this.field_149279_g = ChunkBytes.readFlag(buffer);
			this.extractedData = new S21PacketChunkData.Extracted();
			this.extractedData.dataSize = buffer.readInt();
			this.extractedData.data = buffer.readByteArray();
			ci.cancel();
		}
	}

	@Inject(method = "readPacketData", at = @At("RETURN"))
	private void versionextra$readOld(final PacketBuffer buffer, final CallbackInfo ci) {
		this.extractedData.dataSize = ChunkBytes.onlyOld(this.extractedData.dataSize);
	}
}
