package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ServerConfigurationManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Lets players come back above a tower that is built over their spawn point. */
@Mixin(ServerConfigurationManager.class)
public abstract class RespawnMixin {
	@Shadow
	@Final
	private MinecraftServer mcServer;

	@ModifyConstant(method = "recreatePlayerEntity", constant = @Constant(doubleValue = 256.0))
	private double versionextra$searchUpTo(final double top, final EntityPlayerMP player, final int dimension, final boolean keepsAll) {
		return Heights.top(this.mcServer.worldServerForDimension(player.dimension));
	}
}
