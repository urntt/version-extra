package com.urntt.versionextra.mixin.piston;

import com.urntt.versionextra.block.Pushed;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.state.BlockPistonStructureHelper;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Slime blocks do not take blocks along that pistons only push: neither those beside them nor those behind them. */
@Mixin(BlockPistonStructureHelper.class)
public abstract class PushOnlyMixin {
	@Shadow
	@Final
	private World world;
	@Shadow
	@Final
	private BlockPos blockToMove;

	/** The row of blocks that starts at {@code origin}. Only the first one starts where the piston pushes. */
	@Inject(method = "func_177251_a", at = @At("HEAD"), cancellable = true)
	private void versionextra$leaveBeside(final BlockPos origin, final CallbackInfoReturnable<Boolean> info) {
		if (!origin.equals(this.blockToMove) && Pushed.isOnlyPushed(this.world.getBlockState(origin).getBlock())) {
			info.setReturnValue(true);
		}
	}

	@Redirect(method = "func_177251_a", at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/block/BlockPistonBase;canPush(Lnet/minecraft/block/Block;Lnet/minecraft/world/World;"
					+ "Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/EnumFacing;Z)Z"))
	private boolean versionextra$leaveBehind(final Block block, final World world, final BlockPos pos, final EnumFacing direction,
			final boolean breaks) {
		return !Pushed.isOnlyPushed(block) && BlockPistonBase.canPush(block, world, pos, direction, breaks);
	}
}
