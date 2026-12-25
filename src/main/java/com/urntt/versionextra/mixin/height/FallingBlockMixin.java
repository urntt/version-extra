package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Blocks that fall for long only break outside the world. */
@Mixin(EntityFallingBlock.class)
public abstract class FallingBlockMixin extends Entity {
	private FallingBlockMixin(final World world) {
		super(world);
	}

	@Redirect(method = "onUpdate", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$isBelow(final BlockPos pos) {
		return Heights.fromBottom(this.worldObj, pos.getY());
	}

	@ModifyConstant(method = "onUpdate", constant = @Constant(intValue = 256))
	private int versionextra$isAbove(final int top) {
		return Heights.top(this.worldObj);
	}
}
