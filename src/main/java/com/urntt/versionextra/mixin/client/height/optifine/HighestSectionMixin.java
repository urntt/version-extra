package com.urntt.versionextra.mixin.client.height.optifine;

import com.urntt.versionextra.height.HeightRange;
import com.urntt.versionextra.height.Heights;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.RenderGlobal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** OptiFine only draws what is below a height that it looks for. */
@Mixin(RenderGlobal.class)
public abstract class HighestSectionMixin {
	@Shadow
	private WorldClient theWorld;

	@ModifyConstant(method = "setupTerrain", constant = @Constant(intValue = 256))
	private int versionextra$highest(final int y) {
		return Heights.top(this.theWorld);
	}

	/** It looks at a part of the world at a time, and until it has seen all of it, it takes for granted that nothing is above 256. */
	@ModifyVariable(method = "setupTerrain", name = "maxChunkY", at = @At(value = "INVOKE_ASSIGN", remap = false,
			target = "Lnet/optifine/render/ChunkVisibility;getMaxChunkY(Lnet/minecraft/world/World;Lnet/minecraft/entity/Entity;I)I"))
	private int versionextra$found(final int y) {
		return y == HeightRange.OLD.top() ? Heights.top(this.theWorld) : y;
	}
}
