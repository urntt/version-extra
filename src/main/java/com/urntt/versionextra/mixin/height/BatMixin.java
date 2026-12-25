package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets bats fly to places below 0. */
@Mixin(EntityBat.class)
public abstract class BatMixin extends Entity {
	private BatMixin(final World world) {
		super(world);
	}

	@Redirect(method = "updateAITasks", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$flyTo(final BlockPos place) {
		return Heights.fromBottom(this.worldObj, place.getY());
	}
}
