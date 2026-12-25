package com.urntt.versionextra.mixin.client.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.util.BlockPos;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets blocks be lit at all heights. */
@Mixin(ChunkCache.class)
public abstract class ChunkCacheLightMixin {
	@Shadow
	protected World worldObj;

	@Redirect(method = {"getLightForExt", "getLightFor"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$isLit(final BlockPos pos) {
		return Heights.asOld(this.worldObj, pos.getY());
	}
}
