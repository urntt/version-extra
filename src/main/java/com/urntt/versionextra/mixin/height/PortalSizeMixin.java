package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.block.BlockPortal;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Lets portals be lit below 0. */
@Mixin(BlockPortal.Size.class)
public abstract class PortalSizeMixin {
	@ModifyConstant(method = "<init>", constant = @Constant(ordinal = 0, expandZeroConditions = Constant.Condition.GREATER_THAN_ZERO))
	private int versionextra$searchTo(final int bottom, final World world, final BlockPos pos, final EnumFacing.Axis axis) {
		return Heights.bottom(world);
	}
}
