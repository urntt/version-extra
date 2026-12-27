package com.urntt.versionextra.mixin.effect;

import com.urntt.versionextra.effect.ExtraEffect;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Whoever weaves gets through cobwebs faster ({@code WebBlock.entityInside}). */
@Mixin(Entity.class)
public abstract class WebMovementMixin {
	/** What is left of the movement. */
	@Unique
	private static final double SIDEWAYS = 0.5;
	@Unique
	private static final double UPWARDS = 0.25;

	@ModifyConstant(method = "moveEntity", constant = @Constant(doubleValue = 0.25, ordinal = 0))
	private double versionextra$moveX(final double left) {
		return this.versionextra$isWeaving() ? SIDEWAYS : left;
	}

	@ModifyConstant(method = "moveEntity", constant = @Constant(doubleValue = 0.05F, ordinal = 0))
	private double versionextra$moveY(final double left) {
		return this.versionextra$isWeaving() ? UPWARDS : left;
	}

	@ModifyConstant(method = "moveEntity", constant = @Constant(doubleValue = 0.25, ordinal = 1))
	private double versionextra$moveZ(final double left) {
		return this.versionextra$isWeaving() ? SIDEWAYS : left;
	}

	@Unique
	private boolean versionextra$isWeaving() {
		return (Object) this instanceof EntityLivingBase && ((EntityLivingBase) (Object) this).isPotionActive(ExtraEffect.WEAVING);
	}
}
