package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import java.util.Random;
import net.minecraft.block.BlockPortal;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Lets zombie pigmen come out of portals at all heights, for which it looks for the ground below them. */
@Mixin(BlockPortal.class)
public abstract class PortalBlockMixin {
	@ModifyConstant(method = "updateTick", constant = @Constant(expandZeroConditions = Constant.Condition.GREATER_THAN_ZERO))
	private int versionextra$searchTo(final int bottom, final World world, final BlockPos pos, final IBlockState state, final Random random) {
		return Heights.bottom(world);
	}
}
