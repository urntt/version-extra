package com.urntt.versionextra.mixin.arrow;

import net.minecraft.entity.projectile.EntityArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Whether an arrow is stuck in a block. */
@Mixin(EntityArrow.class)
public interface ArrowAccessor {
	@Accessor("inGround")
	boolean versionextra$isInGround();
}
