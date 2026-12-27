package com.urntt.versionextra.mixin.observer;

import com.urntt.versionextra.observer.Observers;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells observers of every block that changes. */
@Mixin(World.class)
public abstract class ChangedBlockMixin {
	/** The method is Forge's. When a player places a block, it calls it later than otherwise. */
	@Inject(method = "markAndNotifyBlock", at = @At("RETURN"), remap = false)
	private void versionextra$tellObservers(final BlockPos pos, final Chunk chunk, final IBlockState old, final IBlockState changed,
			final int flags, final CallbackInfo info) {
		World world = (World) (Object) this;
		if (!world.isRemote) {
			Observers.tell(world, pos, flags);
		}
	}
}
