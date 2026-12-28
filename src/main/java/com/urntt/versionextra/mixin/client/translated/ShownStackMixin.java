package com.urntt.versionextra.mixin.client.translated;

import com.urntt.versionextra.client.translated.OriginalItems;
import com.urntt.versionextra.client.translated.ShownStack;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets items that ViaVersion and its family have turned into others say what they were. */
@Mixin(ItemStack.class)
public abstract class ShownStackMixin implements ShownStack {
	@Shadow
	private NBTTagCompound stackTagCompound;
	@Shadow
	private int itemDamage;
	@Shadow
	public int stackSize;
	/** What the stack had when the mod last looked. The server sends another stack whenever something about it changes. */
	@Unique
	private NBTTagCompound versionextra$knownData;
	@Unique
	private int versionextra$knownDamage;
	@Unique
	private ItemStack versionextra$original;

	@Override
	public ItemStack versionextra$shown() {
		ItemStack self = (ItemStack) (Object) this;
		if (this.versionextra$knownData != this.stackTagCompound || this.versionextra$knownDamage != this.itemDamage) {
			this.versionextra$knownData = this.stackTagCompound;
			this.versionextra$knownDamage = this.itemDamage;
			this.versionextra$original = OriginalItems.find(self);
		}
		if (this.versionextra$original == null) {
			return self;
		}
		this.versionextra$original.stackSize = this.stackSize;
		return this.versionextra$original;
	}

	@Inject(method = "getDisplayName", at = @At("HEAD"), cancellable = true)
	private void versionextra$nameOriginal(final CallbackInfoReturnable<String> info) {
		ItemStack self = (ItemStack) (Object) this;
		ItemStack shown = OriginalItems.shown(self);
		if (shown != self) {
			info.setReturnValue(shown.getDisplayName());
		}
	}

	/** ViaBackwards gives what it changes a name, which is not the player's. */
	@Inject(method = "hasDisplayName", at = @At("HEAD"), cancellable = true)
	private void versionextra$isOriginalNamed(final CallbackInfoReturnable<Boolean> info) {
		ItemStack self = (ItemStack) (Object) this;
		ItemStack shown = OriginalItems.shown(self);
		if (shown != self) {
			info.setReturnValue(shown.hasDisplayName());
		}
	}

	@Inject(method = "getTooltip", at = @At("HEAD"), cancellable = true)
	private void versionextra$describeOriginal(final EntityPlayer player, final boolean isAdvanced,
			final CallbackInfoReturnable<List<String>> info) {
		ItemStack self = (ItemStack) (Object) this;
		ItemStack shown = OriginalItems.shown(self);
		if (shown != self) {
			info.setReturnValue(shown.getTooltip(player, isAdvanced));
		}
	}
}
