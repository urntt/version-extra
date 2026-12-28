package com.urntt.versionextra.mixin.client.translated;

import com.urntt.versionextra.client.translated.OriginalItems;
import java.util.List;
import net.minecraft.entity.DataWatcher;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shows what lies on the ground and hangs in frames as what it is. */
@Mixin(DataWatcher.class)
public abstract class EntityStacksMixin {
	@Inject(method = "updateWatchedObjectsFromList", at = @At("HEAD"))
	private void versionextra$showOriginals(final List<DataWatcher.WatchableObject> values, final CallbackInfo info) {
		for (DataWatcher.WatchableObject value : values) {
			if (value.getObject() instanceof ItemStack) {
				value.setObject(OriginalItems.shown((ItemStack) value.getObject()));
			}
		}
	}
}
