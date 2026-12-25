package com.urntt.versionextra.mixin.client.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets it only get dark near the bottom of the world. */
@Mixin(EntityRenderer.class)
public abstract class VoidFogMixin {
	@Redirect(method = "updateFogColor",
			at = @At(value = "FIELD", ordinal = 0, target = "Lnet/minecraft/entity/Entity;lastTickPosY:D", opcode = Opcodes.GETFIELD))
	private double versionextra$aboveBottom(final Entity viewer) {
		return viewer.lastTickPosY - Heights.bottom(viewer.worldObj);
	}
}
