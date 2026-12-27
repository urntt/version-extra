package com.urntt.versionextra.mixin.shulker;

import com.urntt.versionextra.shulker.OpenBoxes;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets the lids of open shulker boxes be solid on every side. */
@Mixin(World.class)
public abstract class LidMixin {
	@Inject(method = "getCollidingBoundingBoxes", at = @At("RETURN"))
	private void versionextra$addLids(final Entity entity, final AxisAlignedBB space, final CallbackInfoReturnable<List<AxisAlignedBB>> info) {
		OpenBoxes.add((World) (Object) this, space, info.getReturnValue());
	}
}
