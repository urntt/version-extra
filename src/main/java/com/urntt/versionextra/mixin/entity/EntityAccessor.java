package com.urntt.versionextra.mixin.entity;

import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** What the game keeps to itself about every entity. */
@Mixin(Entity.class)
public interface EntityAccessor {
	/** How long it still burns, in ticks. */
	@Accessor("fire")
	int versionextra$fire();

	@Accessor("fire")
	void versionextra$setFire(int ticks);

	/** One of the flags that the server and the clients share, such as sneaking. */
	@Invoker("getFlag")
	boolean versionextra$flag(int number);

	@Invoker("setFlag")
	void versionextra$setFlag(int number, boolean value);

	@Invoker("setSize")
	void versionextra$setSize(float width, float height);
}
