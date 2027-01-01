package com.urntt.versionextra.mixin.client.magma;

import com.urntt.versionextra.block.ExtraBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Rain becomes smoke where it falls on magma, as on lava. */
@Mixin(EntityRenderer.class)
public abstract class RainOnMagmaMixin {
	@Unique
	@Redirect(method = "addRainParticles", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/block/Block;getMaterial()Lnet/minecraft/block/material/Material;"))
	private Material versionextra$smoke(final Block block) {
		return block == ExtraBlocks.MAGMA_BLOCK ? Material.lava : block.getMaterial();
	}
}
