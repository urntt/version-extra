package com.urntt.versionextra.mixin.client.height;

import com.urntt.versionextra.height.Heights;
import com.urntt.versionextra.height.Sections;
import net.minecraft.client.renderer.ViewFrustum;
import net.minecraft.util.BlockPos;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the additional sections of chunks. Their order is the same as in the chunks. */
@Mixin(ViewFrustum.class)
public abstract class ViewFrustumMixin {
	@Shadow
	@Final
	protected World world;
	@Shadow
	protected int countChunksY;

	@Inject(method = "setCountChunksXYZ", at = @At("RETURN"))
	private void versionextra$countSections(final int distance, final CallbackInfo ci) {
		if (this.world != null) {
			this.countChunksY = Sections.count(this.world);
		}
	}

	@ModifyArg(method = {"createRenderChunks", "updateChunkPositions"}, index = 1,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/util/BlockPos;<init>(III)V"))
	private int versionextra$lowest(final int y) {
		return this.world == null ? y : Sections.lowest(this.world, y >> Sections.BITS);
	}

	@Redirect(method = "getRenderChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$stored(final BlockPos pos) {
		return Heights.stored(this.world, pos.getY());
	}
}
