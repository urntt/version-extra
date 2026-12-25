package com.urntt.versionextra.mixin.client.height.vanilla;

import com.urntt.versionextra.height.Heights;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets the game go on from one section to the next at all heights when it looks for what to draw. */
@Mixin(RenderGlobal.class)
public abstract class NextSectionMixin {
	@Shadow
	private WorldClient theWorld;

	@Redirect(method = "getRenderChunkOffset", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$isInside(final BlockPos pos) {
		return Heights.asOld(this.theWorld, pos.getY());
	}
}
