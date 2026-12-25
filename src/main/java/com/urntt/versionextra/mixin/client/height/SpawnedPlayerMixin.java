package com.urntt.versionextra.mixin.client.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Moves players who come into a world out of its blocks at all heights. */
@Mixin(Entity.class)
public abstract class SpawnedPlayerMixin {
	@Shadow
	public World worldObj;

	@ModifyConstant(method = "preparePlayerToSpawn", constant = @Constant(doubleValue = 0.0, ordinal = 0))
	private double versionextra$from(final double bottom) {
		return Heights.bottom(this.worldObj);
	}

	@ModifyConstant(method = "preparePlayerToSpawn", constant = @Constant(doubleValue = 256.0))
	private double versionextra$to(final double top) {
		return Heights.top(this.worldObj);
	}
}
