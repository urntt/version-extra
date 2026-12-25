package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Growth;
import java.util.Random;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenBigMushroom;
import net.minecraft.world.gen.feature.WorldGenForest;
import net.minecraft.world.gen.feature.WorldGenSavannaTree;
import net.minecraft.world.gen.feature.WorldGenTaiga2;
import net.minecraft.world.gen.feature.WorldGenTrees;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Gives trees and huge mushrooms that players grow more room below and above. */
@Mixin({WorldGenTrees.class, WorldGenForest.class, WorldGenSavannaTree.class, WorldGenTaiga2.class, WorldGenBigMushroom.class})
public abstract class GrownTreeMixin {
	@Redirect(method = "generate", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$standsInWorld(final BlockPos place, final World world, final Random random, final BlockPos pos) {
		return place.getY() - Growth.bottom(world);
	}

	@ModifyConstant(method = "generate", constant = @Constant(intValue = 256))
	private int versionextra$growUpTo(final int top, final World world, final Random random, final BlockPos pos) {
		return Growth.top(world);
	}
}
