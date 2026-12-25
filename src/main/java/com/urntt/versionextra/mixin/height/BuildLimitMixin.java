package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets players build up to the top. */
@Mixin(NetHandlerPlayServer.class)
public abstract class BuildLimitMixin {
	@Shadow
	public EntityPlayerMP playerEntity;

	@Redirect(method = {"processPlayerDigging", "processPlayerBlockPlacement"},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;getBuildLimit()I"))
	private int versionextra$buildUpTo(final MinecraftServer server) {
		return Heights.buildLimit(this.playerEntity.worldObj, server.getBuildLimit());
	}
}
