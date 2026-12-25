package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.height.HeightRange;
import com.urntt.versionextra.height.Heights;
import com.urntt.versionextra.height.TallWorld;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets worlds have blocks further down and up. */
@Mixin(World.class)
public abstract class TallWorldMixin implements TallWorld {
	@Unique
	private static final String versionextra$GET_Y = "Lnet/minecraft/util/BlockPos;getY()I";

	@Unique
	private int versionextra$bottom;
	/** Counted from 1.8.9's top, so that it is right before the world knows what it is. */
	@Unique
	private int versionextra$above;

	@Override
	public int versionextra$bottom() {
		return this.versionextra$bottom;
	}

	@Override
	public int versionextra$top() {
		return HeightRange.OLD.top() + this.versionextra$above;
	}

	@Inject(method = "<init>", at = @At("RETURN"))
	private void versionextra$chooseHeights(final CallbackInfo ci) {
		HeightRange heights = VersionExtraMod.proxy.heights((World) (Object) this);
		this.versionextra$bottom = heights.bottom();
		this.versionextra$above = heights.top() - HeightRange.OLD.top();
	}

	@Redirect(method = "isValid", at = @At(value = "INVOKE", target = versionextra$GET_Y))
	private int versionextra$isInside(final BlockPos pos) {
		return Heights.asOld((World) (Object) this, pos.getY());
	}

	@Redirect(method = {"canBlockFreezeBody", "canSnowAtBody"}, remap = false, at = @At(value = "INVOKE", target = versionextra$GET_Y, remap = true))
	private int versionextra$canFreeze(final BlockPos pos) {
		return Heights.asOld((World) (Object) this, pos.getY());
	}

	@ModifyConstant(method = "isAreaLoaded(IIIIIIZ)Z", constant = @Constant(intValue = 0, ordinal = 0,
			expandZeroConditions = Constant.Condition.GREATER_THAN_OR_EQUAL_TO_ZERO))
	private int versionextra$loadedFrom(final int bottom) {
		return this.versionextra$bottom;
	}

	@ModifyConstant(method = {"isAreaLoaded(IIIIIIZ)Z", "getLight(Lnet/minecraft/util/BlockPos;)I", "getLight(Lnet/minecraft/util/BlockPos;Z)I"},
			constant = @Constant(intValue = 256))
	private int versionextra$top(final int top) {
		return this.versionextra$top();
	}

	@ModifyConstant(method = {"getLight(Lnet/minecraft/util/BlockPos;)I", "getLight(Lnet/minecraft/util/BlockPos;Z)I"}, constant = @Constant(intValue = 255))
	private int versionextra$highest(final int highest) {
		return this.versionextra$top() - 1;
	}

	@Redirect(method = {"getLight(Lnet/minecraft/util/BlockPos;)I", "getLight(Lnet/minecraft/util/BlockPos;Z)I", "getLightFor"},
			at = @At(value = "INVOKE", ordinal = 0, target = versionextra$GET_Y))
	private int versionextra$isDark(final BlockPos pos) {
		return pos.getY() - this.versionextra$bottom;
	}

	/** Below the bottom, it is as bright as at the bottom. */
	@ModifyArg(method = "getLightFor", index = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/util/BlockPos;<init>(III)V"))
	private int versionextra$lowest(final int lowest) {
		return this.versionextra$bottom;
	}

	@Redirect(method = "getTopSolidOrLiquidBlock", at = @At(value = "INVOKE", target = versionextra$GET_Y))
	private int versionextra$searchDown(final BlockPos pos) {
		return pos.getY() - this.versionextra$bottom;
	}

	/** The height above the highest block. */
	@Inject(method = {"getHeight()I", "getActualHeight"}, at = @At("HEAD"), cancellable = true)
	private void versionextra$height(final CallbackInfoReturnable<Integer> cir) {
		if (this.versionextra$above != 0) {
			cir.setReturnValue(this.versionextra$top());
		}
	}

	/** Whoever wants everything from 0 on to be drawn anew means everything. */
	@ModifyVariable(method = "markBlockRangeForRenderUpdate(IIIIII)V", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private int versionextra$drawFrom(final int y) {
		return y == HeightRange.OLD.bottom() ? this.versionextra$bottom : y;
	}

	@ModifyVariable(method = "markBlockRangeForRenderUpdate(IIIIII)V", at = @At("HEAD"), argsOnly = true, ordinal = 4)
	private int versionextra$drawTo(final int y) {
		return y == HeightRange.OLD.top() ? this.versionextra$top() : y;
	}
}
