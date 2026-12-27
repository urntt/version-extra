package com.urntt.versionextra.mixin.client.item;

import com.urntt.versionextra.client.crossbow.CrossbowArms;
import com.urntt.versionextra.client.spear.SpearArms;
import com.urntt.versionextra.client.trident.TridentLooks;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives players both hands at a crossbow, and raises the one with a spear or with which they throw a trident. */
@Mixin(ModelBiped.class)
public abstract class WeaponArmMixin {
	/** Right before the arms swing. */
	@Inject(method = "setRotationAngles", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, ordinal = 0,
			target = "Lnet/minecraft/client/model/ModelBiped;swingProgress:F"))
	private void versionextra$poseWeaponArms(final float limbSwing, final float limbSwingAmount, final float age, final float headYaw,
			final float headPitch, final float scale, final Entity entity, final CallbackInfo info) {
		CrossbowArms.pose((ModelBiped) (Object) this, entity);
		TridentLooks.pose((ModelBiped) (Object) this, entity);
		SpearArms.pose((ModelBiped) (Object) this, entity, age);
	}
}
