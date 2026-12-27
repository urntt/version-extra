package com.urntt.versionextra.mixin.client.spyglass;

import com.urntt.versionextra.client.spyglass.Scope;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.particle.EntitySpellParticleFX;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The swirls of potions do not cover what is seen through a spyglass ({@code SpellParticle}). */
@Mixin(EntitySpellParticleFX.class)
public abstract class ScopedSwirlMixin extends EntityFX {
	private ScopedSwirlMixin(final World world, final double x, final double y, final double z) {
		super(world, x, y, z);
	}

	@Inject(method = "renderParticle", at = @At("HEAD"), cancellable = true)
	private void versionextra$hide(final WorldRenderer buffer, final Entity viewer, final float partialTicks, final float rotationX,
			final float rotationZ, final float rotationYZ, final float rotationXY, final float rotationXZ, final CallbackInfo info) {
		if (Scope.hides(this.posX, this.posY, this.posZ)) {
			info.cancel();
		}
	}
}
