package com.urntt.versionextra.mixin.projectile;

import com.urntt.versionextra.projectile.BlockHits;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Tells a block that the bobber of a fishing rod hit it. */
@Mixin(EntityFishHook.class)
public abstract class HookHitMixin {
	/** 1.8.9 forgets in the next tick that the bobber lies on a block, and lets it hit that block again and again. */
	@Unique
	private BlockPos versionextra$lastHit;

	/** The second time that {@code onUpdate} sets the field is where the bobber hits a block. */
	@ModifyVariable(method = "onUpdate", ordinal = 0, at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD, ordinal = 1,
			target = "Lnet/minecraft/entity/projectile/EntityFishHook;inGround:Z"))
	private MovingObjectPosition versionextra$hitBlock(final MovingObjectPosition target) {
		if (target != null && !target.getBlockPos().equals(this.versionextra$lastHit)) {
			this.versionextra$lastHit = target.getBlockPos();
			BlockHits.hit((Entity) (Object) this, target);
		}
		return target;
	}
}
