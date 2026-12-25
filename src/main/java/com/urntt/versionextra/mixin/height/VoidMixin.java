package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Lets the void begin as far below the lowest blocks as before. */
@Mixin(Entity.class)
public abstract class VoidMixin {
	@ModifyConstant(method = "onEntityUpdate", constant = @Constant(doubleValue = -64.0))
	private double versionextra$voidFrom(final double height) {
		return Heights.bottom(((Entity) (Object) this).worldObj) + height;
	}
}
