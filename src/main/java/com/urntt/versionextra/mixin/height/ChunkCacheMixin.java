package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.util.BlockPos;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets mobs find their way at all heights. */
@Mixin(ChunkCache.class)
public abstract class ChunkCacheMixin {
	@Shadow
	protected World worldObj;

	@Redirect(method = "getBlockState", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$isInside(final BlockPos pos) {
		return Heights.asOld(this.worldObj, pos.getY());
	}
}
