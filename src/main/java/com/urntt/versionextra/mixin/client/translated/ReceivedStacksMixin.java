package com.urntt.versionextra.mixin.client.translated;

import com.urntt.versionextra.client.translated.OriginalItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S04PacketEntityEquipment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives others the items that they really hold and wear. The player's own stay those that the server sent, which their computer acts on. */
@Mixin(S04PacketEntityEquipment.class)
public abstract class ReceivedStacksMixin {
	@Shadow
	private int entityID;

	@Inject(method = "getItemStack", at = @At("RETURN"), cancellable = true)
	private void versionextra$equipOriginal(final CallbackInfoReturnable<ItemStack> info) {
		EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
		if (player == null || this.entityID != player.getEntityId()) {
			info.setReturnValue(OriginalItems.shown(info.getReturnValue()));
		}
	}
}
