package com.urntt.versionextra.mixin.client.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets entities be lit at all heights. */
@Mixin(World.class)
public abstract class ClientLightMixin {
	@Redirect(method = "getLightFromNeighborsFor", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$isBelow(final BlockPos pos) {
		return Heights.fromBottom((World) (Object) this, pos.getY());
	}

	@ModifyArg(method = "getLightFromNeighborsFor", index = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/util/BlockPos;<init>(III)V"))
	private int versionextra$lowestLit(final int lowest) {
		return Heights.bottom((World) (Object) this);
	}
}
