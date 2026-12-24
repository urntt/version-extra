package com.urntt.versionextra.mixin.glide;

import net.minecraft.entity.item.EntityFireworkRocket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** For how long a firework rocket has flown and will fly, in ticks. */
@Mixin(EntityFireworkRocket.class)
public interface RocketAccessor {
	@Accessor("fireworkAge")
	int versionextra$age();

	@Accessor("fireworkAge")
	void versionextra$setAge(int ticks);

	@Accessor("lifetime")
	int versionextra$lifetime();
}
