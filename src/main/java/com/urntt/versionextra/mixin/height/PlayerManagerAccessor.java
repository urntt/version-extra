package com.urntt.versionextra.mixin.height;

import java.util.List;
import net.minecraft.server.management.PlayerManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reaches the chunks that a world tells its players about in this tick. */
@Mixin(PlayerManager.class)
public interface PlayerManagerAccessor {
	@Accessor("playerInstancesToUpdate")
	List<Object> versionextra$changedChunks();
}
