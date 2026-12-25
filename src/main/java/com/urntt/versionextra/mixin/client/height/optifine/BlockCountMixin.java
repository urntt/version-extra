package com.urntt.versionextra.mixin.client.height.optifine;

import com.urntt.versionextra.height.Heights;
import net.minecraft.client.Minecraft;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** OptiFine counts the blocks of a section to guess how long drawing it takes, and looks for them where 1.8.9 would have them. */
@Pseudo
@Mixin(targets = "net.optifine.util.RenderChunkUtils")
public abstract class BlockCountMixin {
	@Redirect(method = "getCountBlocks", remap = false, at = @At(value = "INVOKE", remap = true, target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private static int versionextra$stored(final BlockPos pos) {
		return Heights.stored(Minecraft.getMinecraft().theWorld, pos.getY());
	}
}
