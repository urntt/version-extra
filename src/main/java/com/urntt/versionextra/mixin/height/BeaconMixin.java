package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBeacon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Lets beacons work at all heights. */
@Mixin(TileEntityBeacon.class)
public abstract class BeaconMixin extends TileEntity {
	@ModifyConstant(method = "updateSegmentColors", constant = @Constant(intValue = 256))
	private int versionextra$shineUpTo(final int top) {
		return Heights.top(this.worldObj);
	}

	@ModifyConstant(method = "updateSegmentColors", constant = @Constant(ordinal = 0, expandZeroConditions = Constant.Condition.LESS_THAN_ZERO))
	private int versionextra$standOn(final int bottom) {
		return Heights.bottom(this.worldObj);
	}
}
