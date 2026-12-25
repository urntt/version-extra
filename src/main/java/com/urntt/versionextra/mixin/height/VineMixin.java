package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import java.util.Random;
import net.minecraft.block.BlockVine;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets vines grow at all heights. */
@Mixin(BlockVine.class)
public abstract class VineMixin {
	@ModifyConstant(method = "updateTick", constant = @Constant(intValue = 255))
	private int versionextra$growUpTo(final int highest, final World world, final BlockPos pos, final IBlockState state, final Random random) {
		return Heights.top(world) - 1;
	}

	@Redirect(method = "updateTick", at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$growDown(final BlockPos place, final World world, final BlockPos pos, final IBlockState state, final Random random) {
		return Heights.fromBottom(world, place.getY());
	}
}
