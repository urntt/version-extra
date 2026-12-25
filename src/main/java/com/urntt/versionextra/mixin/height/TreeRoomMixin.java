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
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Lets the trees that look at each height of their room do so below 0. */
@Mixin({WorldGenTrees.class, WorldGenForest.class, WorldGenSavannaTree.class, WorldGenTaiga2.class, WorldGenBigMushroom.class})
public abstract class TreeRoomMixin {
	@ModifyConstant(method = "generate", constant = @Constant(ordinal = 0, expandZeroConditions = Constant.Condition.GREATER_THAN_OR_EQUAL_TO_ZERO))
	private int versionextra$growFrom(final int bottom, final World world, final Random random, final BlockPos pos) {
		return Growth.bottom(world);
	}
}
