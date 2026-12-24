package com.urntt.versionextra.mixin.client.glide;

import com.urntt.versionextra.client.glide.GlidingLooks;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses the head and limbs of gliding players. */
@Mixin(ModelBiped.class)
public abstract class GlidingModelMixin {
	/** The game has just swung the limbs for walking, and goes on with what comes on top of that. */
	@Inject(method = "setRotationAngles", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, ordinal = 0,
			target = "Lnet/minecraft/client/model/ModelBiped;isRiding:Z"))
	private void versionextra$poseGlider(final float limbSwing, final float limbSwingAmount, final float age, final float headYaw,
			final float headPitch, final float scale, final Entity entity, final CallbackInfo ci) {
		GlidingLooks.pose((ModelBiped) (Object) this, entity);
	}
}
