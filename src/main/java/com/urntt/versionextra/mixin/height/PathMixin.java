package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.entity.Entity;
import net.minecraft.world.pathfinder.WalkNodeProcessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Lets mobs jump down to places below 0. */
@Mixin(WalkNodeProcessor.class)
public abstract class PathMixin {
	@ModifyConstant(method = "getSafePoint", constant = {
			@Constant(ordinal = 1, expandZeroConditions = Constant.Condition.GREATER_THAN_ZERO),
			@Constant(ordinal = 2, expandZeroConditions = Constant.Condition.GREATER_THAN_ZERO)
	})
	private int versionextra$jumpDownTo(final int bottom, final Entity mob, final int x, final int y, final int z, final int stepHeight) {
		return Heights.bottom(mob.worldObj);
	}
}
