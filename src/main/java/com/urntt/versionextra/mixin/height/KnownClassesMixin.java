package com.urntt.versionextra.mixin.height;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.ClassInheritanceMultiMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The client and the server of the player's own world share the list of classes that entities are looked up by, which each part
 * of a chunk goes through when it is made. In vanilla, a chunk is now and then lost when one of them adds to it at that
 * moment, and taller chunks have more parts.
 */
@Mixin(ClassInheritanceMultiMap.class)
public abstract class KnownClassesMixin {
	@Shadow
	@Final
	@Mutable
	private static Set<Class<?>> field_181158_a;

	@Inject(method = "<clinit>", at = @At("RETURN"))
	private static void versionextra$shareKnownClasses(final CallbackInfo info) {
		field_181158_a = Collections.newSetFromMap(new ConcurrentHashMap<>());
	}
}
