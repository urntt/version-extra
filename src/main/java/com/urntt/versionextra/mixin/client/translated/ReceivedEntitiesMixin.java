package com.urntt.versionextra.mixin.client.translated;

import com.urntt.versionextra.client.translated.OriginalEntities;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.S0EPacketSpawnObject;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the mod about entities that may have been others. */
@Mixin(NetHandlerPlayClient.class)
public abstract class ReceivedEntitiesMixin {
	@Shadow
	private WorldClient clientWorldController;

	@Inject(method = "handleSpawnObject", at = @At("RETURN"))
	private void versionextra$findOriginal(final S0EPacketSpawnObject told, final CallbackInfo info) {
		OriginalEntities.onAppeared(this.clientWorldController, told);
	}

	@Inject(method = "handleEntityVelocity", at = @At("RETURN"))
	private void versionextra$findOriginal(final S12PacketEntityVelocity told, final CallbackInfo info) {
		OriginalEntities.onMoving(this.clientWorldController, told.getEntityID(), told.getMotionX(), told.getMotionY(), told.getMotionZ());
	}
}
