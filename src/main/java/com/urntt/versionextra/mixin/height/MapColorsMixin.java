package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemMap;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Lets maps show columns whose highest block is below 0. */
@Mixin(ItemMap.class)
public abstract class MapColorsMixin {
	@ModifyConstant(method = "updateMapData", constant = @Constant(intValue = 1, ordinal = 7))
	private int versionextra$hasBlocks(final int lowest, final World world, final Entity viewer, final MapData data) {
		return Heights.bottom(world) + lowest;
	}

	@ModifyConstant(method = "updateMapData", constant = {
			@Constant(ordinal = 0, expandZeroConditions = Constant.Condition.GREATER_THAN_ZERO),
			@Constant(ordinal = 1, expandZeroConditions = Constant.Condition.GREATER_THAN_ZERO),
			@Constant(ordinal = 2, expandZeroConditions = Constant.Condition.GREATER_THAN_ZERO)
	})
	private int versionextra$searchTo(final int bottom, final World world, final Entity viewer, final MapData data) {
		return Heights.bottom(world);
	}
}
