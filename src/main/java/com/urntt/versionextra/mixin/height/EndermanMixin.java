package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Lets endermen teleport to places below 0. */
@Mixin(EntityEnderman.class)
public abstract class EndermanMixin extends Entity {
	private EndermanMixin(final World world) {
		super(world);
	}

	@ModifyConstant(method = "teleportTo", constant = @Constant(ordinal = 0, expandZeroConditions = Constant.Condition.GREATER_THAN_ZERO))
	private int versionextra$searchTo(final int bottom) {
		return Heights.bottom(this.worldObj);
	}
}
