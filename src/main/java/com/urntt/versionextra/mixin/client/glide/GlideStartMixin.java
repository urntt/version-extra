package com.urntt.versionextra.mixin.client.glide;

import com.urntt.versionextra.client.glide.GlideSound;
import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.network.ExtraNetwork;
import com.urntt.versionextra.network.StartGlideMessage;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MovementInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pressing jump in the air spreads the wings ({@code LocalPlayer.aiStep}). */
@Mixin(EntityPlayerSP.class)
public abstract class GlideStartMixin extends AbstractClientPlayer {
	@Shadow
	public MovementInput movementInput;
	@Shadow
	protected Minecraft mc;

	@Unique
	private boolean versionextra$heldJump;
	@Unique
	private boolean versionextra$flew;
	@Unique
	private boolean versionextra$glided;

	private GlideStartMixin() {
		super(null, null);
	}

	@Inject(method = "onLivingUpdate", at = @At("HEAD"))
	private void versionextra$rememberKeys(final CallbackInfo ci) {
		this.versionextra$heldJump = this.movementInput.jump;
		this.versionextra$flew = this.capabilities.isFlying;
	}

	/** After the keys were read and creative flight was turned on or off. */
	@Inject(method = "onLivingUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityPlayerSP;isRidingHorse()Z"))
	private void versionextra$startGliding(final CallbackInfo ci) {
		if (this.movementInput.jump && !this.versionextra$heldJump && this.capabilities.isFlying == this.versionextra$flew
				&& !this.isOnLadder() && Gliding.start(this)) {
			ExtraNetwork.sendToServer(new StartGlideMessage());
		}
		boolean isGliding = Gliding.isGliding(this);
		if (isGliding && !this.versionextra$glided) {
			this.mc.getSoundHandler().playSound(new GlideSound((EntityPlayerSP) (Object) this));
		}
		this.versionextra$glided = isGliding;
	}

	/** Nobody starts to sprint on their wings ({@code LocalPlayer.canStartSprinting}), but who already does goes on. */
	@Inject(method = "setSprinting", at = @At("HEAD"), cancellable = true)
	private void versionextra$keepFromSprinting(final boolean isSprinting, final CallbackInfo ci) {
		if (isSprinting && !this.isSprinting() && Gliding.isGliding(this) && !this.isInsideOfMaterial(Material.water)) {
			ci.cancel();
		}
	}
}
