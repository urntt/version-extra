package com.urntt.versionextra.mixin.client.height;

import com.urntt.versionextra.height.HeightRange;
import com.urntt.versionextra.height.Heights;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Draws the world, what is in it, and its border at all heights. */
@Mixin(RenderGlobal.class)
public abstract class DrawnWorldMixin {
	/** How far from the end of the world the game looks for the first section to draw when the camera is outside. */
	@Unique
	private static final int versionextra$HALF_SECTION = 8;

	@Shadow
	private WorldClient theWorld;

	@Redirect(method = "renderEntities", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$entitiesAt(final BlockPos pos) {
		return Heights.stored(this.theWorld, pos.getY());
	}

	@ModifyConstant(method = "setupTerrain", constant = @Constant(intValue = 248))
	private int versionextra$seenFromAbove(final int y) {
		return Heights.top(this.theWorld) - versionextra$HALF_SECTION;
	}

	@ModifyConstant(method = "setupTerrain", constant = @Constant(intValue = versionextra$HALF_SECTION, ordinal = 0))
	private int versionextra$seenFromBelow(final int y) {
		return Heights.bottom(this.theWorld) + versionextra$HALF_SECTION;
	}

	@Redirect(method = "renderWorldBorder",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/WorldRenderer;pos(DDD)Lnet/minecraft/client/renderer/WorldRenderer;"))
	private WorldRenderer versionextra$borderAt(final WorldRenderer renderer, final double x, final double y, final double z) {
		return renderer.pos(x, y > HeightRange.OLD.bottom() ? Heights.top(this.theWorld) : Heights.bottom(this.theWorld), z);
	}

	/** Keeps the pattern as large as it is. */
	@ModifyConstant(method = "renderWorldBorder", constant = @Constant(floatValue = 128.0F))
	private float versionextra$borderPattern(final float height) {
		return height * (Heights.top(this.theWorld) - Heights.bottom(this.theWorld)) / HeightRange.OLD.top();
	}
}
