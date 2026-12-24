package com.urntt.versionextra.mixin.client.glide;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.layers.LayerArmorBase;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The shimmer of enchanted armor. */
@Mixin(LayerArmorBase.class)
public interface ArmorLayerAccessor {
	@Invoker("renderGlint")
	void versionextra$renderGlint(EntityLivingBase wearer, ModelBase model, float limbSwing, float limbSwingAmount, float partialTicks,
			float age, float headYaw, float headPitch, float scale);
}
