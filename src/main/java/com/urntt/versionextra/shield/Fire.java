package com.urntt.versionextra.shield;

import com.urntt.versionextra.mixin.entity.EntityAccessor;
import net.minecraft.entity.Entity;

/** How long entities still burn, in ticks. The game only lets others set them on fire and put them out. */
public final class Fire {
	private Fire() {
	}

	public static int ticks(final Entity entity) {
		return ((EntityAccessor) entity).versionextra$fire();
	}

	public static void set(final Entity entity, final int ticks) {
		((EntityAccessor) entity).versionextra$setFire(ticks);
	}
}
