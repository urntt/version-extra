package com.urntt.versionextra.mixin.client.shield;

import com.urntt.versionextra.client.shield.ShieldArms;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives players the newer game's pose while they hold a shield up. */
@Mixin(ModelBiped.class)
public abstract class ShieldArmMixin {
	@Inject(method = "setRotationAngles", at = @At("HEAD"))
	private void versionextra$startShieldArm(final float limbSwing, final float limbSwingAmount, final float age, final float headYaw,
			final float headPitch, final float scale, final Entity entity, final CallbackInfo info) {
		ShieldArms.start((ModelBiped) (Object) this, entity);
	}

	/** Right before the arms swing. */
	@Inject(method = "setRotationAngles", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, ordinal = 0,
			target = "Lnet/minecraft/client/model/ModelBiped;swingProgress:F"))
	private void versionextra$poseShieldArm(final float limbSwing, final float limbSwingAmount, final float age, final float headYaw,
			final float headPitch, final float scale, final Entity entity, final CallbackInfo info) {
		ShieldArms.pose((ModelBiped) (Object) this, entity);
	}
}
