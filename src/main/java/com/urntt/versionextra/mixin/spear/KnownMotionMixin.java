package com.urntt.versionextra.mixin.spear;

import com.urntt.versionextra.spear.KnownMotion;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.util.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers how each player moved last. What 1.8.9 remembers is gone while the player's own tick runs, in the middle of this method. */
@Mixin(NetHandlerPlayServer.class)
public abstract class KnownMotionMixin implements KnownMotion.Holder {
	@Shadow
	public EntityPlayerMP playerEntity;
	@Shadow
	private double lastPosX;
	@Shadow
	private double lastPosY;
	@Shadow
	private double lastPosZ;
	@Unique
	private Vec3 versionextra$motion = new Vec3(0.0, 0.0, 0.0);

	@Override
	public Vec3 versionextra$motion() {
		return this.versionextra$motion;
	}

	@Inject(method = "processPlayer", at = @At("RETURN"))
	private void versionextra$rememberMotion(final C03PacketPlayer packet, final CallbackInfo info) {
		this.versionextra$motion = this.playerEntity.getPositionVector().subtract(this.lastPosX, this.lastPosY, this.lastPosZ);
	}
}
