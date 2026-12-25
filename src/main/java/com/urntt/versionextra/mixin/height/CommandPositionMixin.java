package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.NumberInvalidException;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets commands name places at all heights. */
@Mixin(CommandBase.class)
public abstract class CommandPositionMixin {
	@Redirect(method = "parseBlockPos", at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/command/CommandBase;parseDouble(DLjava/lang/String;IIZ)D"))
	private static double versionextra$readHeight(final double base, final String input, final int bottom, final int top, final boolean centers,
			final ICommandSender sender, final String[] args, final int index, final boolean centersBlock) throws NumberInvalidException {
		World world = sender.getEntityWorld();
		return CommandBase.parseDouble(base, input, world == null ? bottom : Heights.bottom(world), world == null ? top : Heights.top(world), centers);
	}
}
