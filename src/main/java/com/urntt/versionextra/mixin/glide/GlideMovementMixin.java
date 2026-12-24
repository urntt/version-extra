package com.urntt.versionextra.mixin.glide;

import com.urntt.versionextra.glide.Gliding;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves gliding players. */
@Mixin(EntityLivingBase.class)
public abstract class GlideMovementMixin {
	private static final float SWING_SPEED = 4.0F;
	private static final float SWING_CHANGE = 0.4F;

	@Shadow
	public float limbSwing;
	@Shadow
	public float limbSwingAmount;
	@Shadow
	public float prevLimbSwingAmount;

	@Inject(method = "moveEntityWithHeading", at = @At("HEAD"), cancellable = true)
	private void versionextra$glide(final float strafe, final float forward, final CallbackInfo ci) {
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		if (self instanceof EntityPlayer && Gliding.travel((EntityPlayer) self)) {
			this.prevLimbSwingAmount = this.limbSwingAmount;
			double x = self.posX - self.prevPosX;
			double z = self.posZ - self.prevPosZ;
			float swing = Math.min(MathHelper.sqrt_double(x * x + z * z) * SWING_SPEED, 1.0F);
			this.limbSwingAmount += (swing - this.limbSwingAmount) * SWING_CHANGE;
			this.limbSwing += this.limbSwingAmount;
			ci.cancel();
		}
	}
}
