package com.urntt.versionextra.mixin.client.height;

import com.urntt.versionextra.client.height.FarSections;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.S21PacketChunkData;
import net.minecraft.network.play.server.S33PacketUpdateSign;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Takes the sections of newer servers' chunks that came in chunks of their own. */
@Mixin(NetHandlerPlayClient.class)
public abstract class FarChunksMixin {
	/** From here on, the methods run on the client's own thread. */
	@Unique
	private static final String versionextra$CHECK = "Lnet/minecraft/network/PacketThreadUtil;checkThreadAndEnqueue(Lnet/minecraft/network/Packet;"
			+ "Lnet/minecraft/network/INetHandler;Lnet/minecraft/util/IThreadListener;)V";

	@Shadow
	private WorldClient clientWorldController;

	@Shadow
	public abstract void handleUpdateTileEntity(S35PacketUpdateTileEntity packet);

	@Shadow
	public abstract void handleUpdateSign(S33PacketUpdateSign packet);

	@Inject(method = "handleChunkData", at = @At(value = "INVOKE", target = versionextra$CHECK, shift = At.Shift.AFTER), cancellable = true)
	private void versionextra$takeFarChunk(final S21PacketChunkData packet, final CallbackInfo ci) {
		if (FarSections.take(packet)) {
			ci.cancel();
		}
	}

	@Redirect(method = "handleChunkData", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/chunk/Chunk;fillChunk([BIZ)V"))
	private void versionextra$addFarSections(final Chunk chunk, final byte[] data, final int sections, final boolean isWhole) {
		chunk.fillChunk(data, sections, isWhole);
		FarSections.addTo(chunk);
	}

	@Inject(method = "handleUpdateTileEntity", at = @At(value = "INVOKE", target = versionextra$CHECK, shift = At.Shift.AFTER), cancellable = true)
	private void versionextra$updateNear(final S35PacketUpdateTileEntity packet, final CallbackInfo ci) {
		BlockPos pos = FarSections.near(this.clientWorldController, packet.getPos());
		if (pos != null) {
			this.handleUpdateTileEntity(new S35PacketUpdateTileEntity(pos, packet.getTileEntityType(), FarSections.moved(packet.getNbtCompound(), pos)));
			ci.cancel();
		}
	}

	@Inject(method = "handleUpdateSign", at = @At(value = "INVOKE", target = versionextra$CHECK, shift = At.Shift.AFTER), cancellable = true)
	private void versionextra$writeNear(final S33PacketUpdateSign packet, final CallbackInfo ci) {
		BlockPos pos = FarSections.near(this.clientWorldController, packet.getPos());
		if (pos != null) {
			this.handleUpdateSign(new S33PacketUpdateSign(this.clientWorldController, pos, packet.getLines()));
			ci.cancel();
		}
	}
}
