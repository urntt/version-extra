package com.urntt.versionextra.mixin.client.spear;

import com.urntt.versionextra.spear.ItemSpear;
import com.urntt.versionextra.spear.Stab;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Clicks with a spear stab instead of hitting what the player looks at, and never break blocks. This comes before the mixins of other
 * mods, so that urntt/version-forge can still keep the hands of rowing players busy.
 */
@Mixin(value = Minecraft.class, priority = 900)
public abstract class SpearClickMixin {
	@Shadow
	public EntityPlayerSP thePlayer;
	@Shadow
	public PlayerControllerMP playerController;
	@Shadow
	private int leftClickCounter;

	@Unique
	private boolean versionextra$holdsSpear() {
		return !this.playerController.isSpectator() && ItemSpear.isSpear(this.thePlayer.getHeldItem());
	}

	@Inject(method = "clickMouse", at = @At("HEAD"), cancellable = true)
	private void versionextra$stab(final CallbackInfo info) {
		if (this.leftClickCounter <= 0 && this.versionextra$holdsSpear()) {
			Stab.click(this.thePlayer, this.thePlayer.getHeldItem());
			info.cancel();
		}
	}

	@ModifyVariable(method = "sendClickBlockToController", at = @At("HEAD"), argsOnly = true)
	private boolean versionextra$keepBlock(final boolean isPressed) {
		return isPressed && !this.versionextra$holdsSpear();
	}
}
