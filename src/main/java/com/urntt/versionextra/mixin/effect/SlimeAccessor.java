package com.urntt.versionextra.mixin.effect;

import net.minecraft.entity.monster.EntitySlime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** How large a slime is. */
@Mixin(EntitySlime.class)
public interface SlimeAccessor {
	@Invoker("setSlimeSize")
	void versionextra$setSize(int size);
}
