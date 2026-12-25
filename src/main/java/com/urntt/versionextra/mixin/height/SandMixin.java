package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.block.BlockFalling;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Lets sand and similar blocks fall down to the bottom. */
@Mixin(BlockFalling.class)
public abstract class SandMixin {
	@ModifyConstant(method = "checkFallable", constant = {
			@Constant(expandZeroConditions = Constant.Condition.GREATER_THAN_OR_EQUAL_TO_ZERO),
			@Constant(expandZeroConditions = Constant.Condition.GREATER_THAN_ZERO)
	})
	private int versionextra$fallTo(final int bottom, final World world, final BlockPos pos) {
		return Heights.bottom(world);
	}
}
