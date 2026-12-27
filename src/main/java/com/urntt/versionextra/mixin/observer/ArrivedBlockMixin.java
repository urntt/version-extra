package com.urntt.versionextra.mixin.observer;

import com.urntt.versionextra.observer.Observers;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityPiston;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells an observer that a piston has moved it. */
@Mixin(TileEntityPiston.class)
public abstract class ArrivedBlockMixin {
	@Shadow
	private IBlockState pistonState;

	@Inject(method = {"clearPistonTileEntity", "update"}, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/world/World;notifyBlockOfStateChange(Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/Block;)V"))
	private void versionextra$arrive(final CallbackInfo info) {
		TileEntity moved = (TileEntity) (Object) this;
		if (!moved.getWorld().isRemote) {
			Observers.arrive(moved.getWorld(), moved.getPos(), this.pistonState);
		}
	}
}
