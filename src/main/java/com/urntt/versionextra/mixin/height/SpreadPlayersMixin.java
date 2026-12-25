package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Lets {@code /spreadplayers} find ground at all heights. */
@Mixin(targets = "net.minecraft.command.CommandSpreadPlayers$Position")
public abstract class SpreadPlayersMixin {
	@ModifyConstant(method = {"func_111092_a", "func_111098_b"}, constant = @Constant(doubleValue = 256.0))
	private double versionextra$from(final double top, final World world) {
		return Heights.top(world);
	}

	@ModifyConstant(method = {"func_111092_a", "func_111098_b"}, constant = @Constant(expandZeroConditions = Constant.Condition.GREATER_THAN_ZERO))
	private int versionextra$to(final int bottom, final World world) {
		return Heights.bottom(world);
	}
}
