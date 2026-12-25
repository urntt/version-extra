package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Finds portals at all heights. */
@Mixin(Teleporter.class)
public abstract class PortalSearchMixin {
	@Shadow
	@Final
	protected WorldServer worldServerInstance;

	@ModifyConstant(method = "placeInExistingPortal",
			constant = @Constant(ordinal = 0, expandZeroConditions = Constant.Condition.GREATER_THAN_OR_EQUAL_TO_ZERO))
	private int versionextra$searchTo(final int bottom) {
		return Heights.bottom(this.worldServerInstance);
	}
}
