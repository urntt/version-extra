package com.urntt.versionextra.mixin.client.spyglass;

import com.urntt.versionextra.client.spyglass.SpyglassArms;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Raises the arm of players who look through a spyglass. */
@Mixin(ModelBiped.class)
public abstract class SpyglassArmMixin {
	/** Right before the arms swing. */
	@Inject(method = "setRotationAngles", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, ordinal = 0,
			target = "Lnet/minecraft/client/model/ModelBiped;swingProgress:F"))
	private void versionextra$poseSpyglassArm(final float limbSwing, final float limbSwingAmount, final float age, final float headYaw,
			final float headPitch, final float scale, final Entity entity, final CallbackInfo info) {
		SpyglassArms.pose((ModelBiped) (Object) this, entity);
	}

	@Inject(method = "setRotationAngles", at = @At("RETURN"))
	private void versionextra$steadySpyglassArm(final float limbSwing, final float limbSwingAmount, final float age, final float headYaw,
			final float headPitch, final float scale, final Entity entity, final CallbackInfo info) {
		SpyglassArms.steady((ModelBiped) (Object) this, age, entity);
	}
}
