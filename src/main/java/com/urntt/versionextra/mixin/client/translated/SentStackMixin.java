package com.urntt.versionextra.mixin.client.translated;

import com.urntt.versionextra.client.translated.OriginalItems;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Servers only get to hear about the items that they sent, for example when a player in creative mode picks one from a frame. */
@Mixin(PacketBuffer.class)
public abstract class SentStackMixin {
	@ModifyVariable(method = "writeItemStackToBuffer", at = @At("HEAD"), argsOnly = true)
	private ItemStack versionextra$sendWhatTheyKnow(final ItemStack stack) {
		return OriginalItems.sent(stack);
	}
}
