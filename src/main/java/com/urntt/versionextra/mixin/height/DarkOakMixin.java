package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Growth;
import java.util.Random;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenCanopyTree;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Gives dark oaks that players grow more room below and above. Unlike the other trees, they are built from the height that is compared. */
@Mixin(WorldGenCanopyTree.class)
public abstract class DarkOakMixin {
	@ModifyConstant(method = "generate", constant = @Constant(intValue = 1, ordinal = 0))
	private int versionextra$growFrom(final int lowest, final World world, final Random random, final BlockPos pos) {
		return Growth.bottom(world) + lowest;
	}

	@ModifyConstant(method = "generate", constant = @Constant(intValue = 256))
	private int versionextra$growUpTo(final int top, final World world, final Random random, final BlockPos pos) {
		return Growth.top(world);
	}
}
