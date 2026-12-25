package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.command.CommandClone;
import net.minecraft.command.CommandCompare;
import net.minecraft.command.CommandFill;
import net.minecraft.command.ICommandSender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Lets commands change areas at all heights. */
@Mixin({CommandFill.class, CommandClone.class, CommandCompare.class})
public abstract class CommandAreaMixin {
	@ModifyConstant(method = "processCommand", constant = {
			@Constant(ordinal = 0, expandZeroConditions = Constant.Condition.GREATER_THAN_OR_EQUAL_TO_ZERO),
			@Constant(ordinal = 1, expandZeroConditions = Constant.Condition.GREATER_THAN_OR_EQUAL_TO_ZERO)
	})
	private int versionextra$from(final int bottom, final ICommandSender sender, final String[] args) {
		return Heights.bottom(sender.getEntityWorld());
	}

	@ModifyConstant(method = "processCommand", constant = @Constant(intValue = 256))
	private int versionextra$to(final int top, final ICommandSender sender, final String[] args) {
		return Heights.top(sender.getEntityWorld());
	}
}
