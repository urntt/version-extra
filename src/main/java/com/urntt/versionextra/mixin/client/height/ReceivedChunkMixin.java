package com.urntt.versionextra.mixin.client.height;

import com.urntt.versionextra.height.Heights;
import com.urntt.versionextra.height.Sections;
import com.urntt.versionextra.height.TallChunk;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fills the additional sections of the chunks that the server sends. */
@Mixin(Chunk.class)
public abstract class ReceivedChunkMixin {
	@Shadow
	@Final
	private World worldObj;

	@ModifyArg(method = "fillChunk", index = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/chunk/storage/ExtendedBlockStorage;<init>(IZ)V"))
	private int versionextra$lowest(final int y) {
		return Sections.lowest(this.worldObj, y >> Sections.BITS);
	}

	@Inject(method = "generateHeightMap", at = @At("HEAD"), cancellable = true)
	private void versionextra$findHeights(final CallbackInfo ci) {
		if (Heights.isTall(this.worldObj)) {
			((TallChunk) this).versionextra$findHeights();
			ci.cancel();
		}
	}
}
