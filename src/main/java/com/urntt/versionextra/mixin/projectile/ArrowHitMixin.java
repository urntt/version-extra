package com.urntt.versionextra.mixin.projectile;

import com.urntt.versionextra.projectile.BlockHits;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells a block that an arrow got stuck in it. */
@Mixin(EntityArrow.class)
public abstract class ArrowHitMixin {
	@Shadow
	private int xTile;
	@Shadow
	private int yTile;
	@Shadow
	private int zTile;

	@Inject(method = "onUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;onEntityCollidedWithBlock("
			+ "Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/entity/Entity;)V"))
	private void versionextra$hitBlock(final CallbackInfo info) {
		BlockHits.hit((Entity) (Object) this, new BlockPos(this.xTile, this.yTile, this.zTile));
	}
}
