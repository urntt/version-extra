package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets pistons push blocks at all heights. */
@Mixin(BlockPistonBase.class)
public abstract class PushedBlockMixin {
	@Redirect(method = "canPush", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private static int versionextra$pushAt(final BlockPos place, final Block block, final World world, final BlockPos pos, final EnumFacing direction,
			final boolean destroys) {
		return Heights.edge(world, place.getY());
	}
}
