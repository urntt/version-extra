package com.urntt.versionextra.mixin.client.trim;

import net.minecraft.entity.item.EntityArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** What decides how an armor stand looks. */
@Mixin(EntityArmorStand.class)
public interface ArmorStandAccessor {
	@Invoker("setShowArms")
	void versionextra$setShowArms(boolean showsArms);

	@Invoker("setNoBasePlate")
	void versionextra$setNoBasePlate(boolean hasNoBasePlate);
}
