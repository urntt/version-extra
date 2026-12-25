package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Growth;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenHugeTrees;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Gives huge trees that players grow more room below and above. */
@Mixin(WorldGenHugeTrees.class)
public abstract class HugeTreeMixin {
	@Redirect(method = "func_175926_c", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$standsInWorld(final BlockPos place, final World world, final BlockPos pos, final int height) {
		return place.getY() - Growth.bottom(world);
	}

	@ModifyConstant(method = "func_175926_c", constant = @Constant(ordinal = 0, expandZeroConditions = Constant.Condition.LESS_THAN_ZERO))
	private int versionextra$growFrom(final int bottom, final World world, final BlockPos pos, final int height) {
		return Growth.bottom(world);
	}

	@ModifyConstant(method = "func_175926_c", constant = @Constant(intValue = 256))
	private int versionextra$growUpTo(final int top, final World world, final BlockPos pos, final int height) {
		return Growth.top(world);
	}

	@Redirect(method = "func_175927_a", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$hasGround(final BlockPos place, final BlockPos pos, final World world) {
		return place.getY() - Growth.bottom(world);
	}
}
