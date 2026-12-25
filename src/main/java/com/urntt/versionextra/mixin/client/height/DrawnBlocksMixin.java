package com.urntt.versionextra.mixin.client.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.client.renderer.RegionRenderCache;
import net.minecraft.util.BlockPos;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets blocks be drawn at all heights. */
@Mixin(RegionRenderCache.class)
public abstract class DrawnBlocksMixin extends ChunkCache {
	private DrawnBlocksMixin(final World world, final BlockPos from, final BlockPos to, final int margin) {
		super(world, from, to, margin);
	}

	/** Most versions of OptiFine leave the height to the chunk, so there may be nothing to change. */
	@Redirect(method = "getBlockStateRaw", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/BlockPos;getY()I"), require = 0)
	private int versionextra$isInside(final BlockPos pos) {
		return Heights.asOld(this.worldObj, pos.getY());
	}
}
