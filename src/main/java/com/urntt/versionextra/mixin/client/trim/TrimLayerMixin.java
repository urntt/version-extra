package com.urntt.versionextra.mixin.client.trim;

import com.urntt.versionextra.client.trim.WornTrims;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.entity.layers.LayerArmorBase;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the trim over a piece of armor, and what makes it shimmer over both. */
@Mixin(LayerArmorBase.class)
public abstract class TrimLayerMixin<T extends ModelBase> {
	@Shadow
	@Final
	private RendererLivingEntity<?> renderer;

	@Shadow
	public abstract ItemStack getCurrentArmor(EntityLivingBase wearer, int slot);

	@Shadow
	public abstract T getArmorModel(int slot);

	@Inject(method = "renderLayer", at = @At(value = "FIELD",
			target = "Lnet/minecraft/client/renderer/entity/layers/LayerArmorBase;skipRenderGlint:Z", opcode = Opcodes.GETFIELD))
	private void versionextra$drawTrim(final EntityLivingBase wearer, final float limbSwing, final float limbSwingAmount,
			final float partialTicks, final float age, final float headYaw, final float headPitch, final float scale, final int slot,
			final CallbackInfo ci) {
		ResourceLocation trim = WornTrims.get().texture(this.getCurrentArmor(wearer, slot));
		if (trim != null) {
			this.renderer.bindTexture(trim);
			this.getArmorModel(slot).render(wearer, limbSwing, limbSwingAmount, age, headYaw, headPitch, scale);
		}
	}
}
