package com.urntt.versionextra.mixin.entity;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What a player uses. The game's own methods for it only exist on clients. */
@Mixin(EntityPlayer.class)
public interface PlayerAccessor {
	@Accessor("itemInUse")
	ItemStack versionextra$itemInUse();

	@Accessor("itemInUseCount")
	int versionextra$itemInUseCount();
}
