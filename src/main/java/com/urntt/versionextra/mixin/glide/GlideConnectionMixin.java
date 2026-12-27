package com.urntt.versionextra.mixin.glide;

import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.trident.SpinAttack;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.C03PacketPlayer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What the server lets gliding players do ({@code ServerGamePacketListenerImpl.handleMovePlayer}). */
@Mixin(NetHandlerPlayServer.class)
public abstract class GlideConnectionMixin {
	/** The square of a gliding player's speed may be 300 above what the server expects, and not only 100. */
	private static final double MORE_SPEED = 200.0;
	/** How far they may be in a block. 1.8.9 allows more, and they would sink into ground whose chunk they do not have yet. */
	private static final float DEPTH = 1.0E-5F;

	@Shadow
	public EntityPlayerMP playerEntity;
	@Shadow
	private int floatingTickCount;

	/** Nobody is kicked for gliding, nor for being thrown by a trident. */
	@Inject(method = "processPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;isFlightAllowed()Z"))
	private void versionextra$mayGlide(final C03PacketPlayer packet, final CallbackInfo ci) {
		if (Gliding.isGliding(this.playerEntity) || SpinAttack.isActive(this.playerEntity)) {
			this.floatingTickCount = 0;
		}
	}

	/**
	 * The game adds up the squares of the motions in each direction to know what to expect. Instead of changing the sum, this makes one of
	 * the motions larger, as other mods may already change the limit.
	 */
	@Redirect(method = "processPlayer", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/entity/player/EntityPlayerMP;motionY:D"))
	private double versionextra$mayBeFast(final EntityPlayerMP player) {
		return Gliding.isGliding(player) ? Math.sqrt(player.motionY * player.motionY + MORE_SPEED) : player.motionY;
	}

	@ModifyConstant(method = "processPlayer", constant = @Constant(floatValue = 0.0625F))
	private float versionextra$mayBeInBlocks(final float depth) {
		return Gliding.isGliding(this.playerEntity) ? DEPTH : depth;
	}
}
