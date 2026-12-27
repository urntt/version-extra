package com.urntt.versionextra.mixin.projectile;

import net.minecraft.network.NetHandlerPlayServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where a player was before the last movement that their client told of. */
@Mixin(NetHandlerPlayServer.class)
public interface ConnectionAccessor {
	@Accessor("lastPosX")
	double versionextra$lastX();

	@Accessor("lastPosY")
	double versionextra$lastY();

	@Accessor("lastPosZ")
	double versionextra$lastZ();
}
