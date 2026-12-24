package com.urntt.versionextra.mixin.glide;

import com.urntt.versionextra.glide.GlideState;
import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.glide.GlidingPlayer;
import com.urntt.versionextra.item.ItemElytra;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps the {@link GlideState} of every player. It comes after version-forge, which gives players sizes too. */
@Mixin(value = EntityPlayer.class, priority = 1100)
public abstract class GlidingPlayerMixin implements GlidingPlayer {
	/** The newer game's name for it. */
	@Unique
	private static final String GLIDING_TAG = "FallFlying";
	/** What commands call the slot of the chest. */
	@Unique
	private static final int CHEST_SLOT = 102;

	@Unique
	private final GlideState versionextra$glide = new GlideState();

	@Override
	public GlideState versionextra$glide() {
		return this.versionextra$glide;
	}

	@Inject(method = "onUpdate", at = @At("RETURN"))
	private void versionextra$tickGlide(final CallbackInfo ci) {
		this.versionextra$glide.tick((EntityPlayer) (Object) this);
	}

	/** Before version-forge, whose eye heights would otherwise be returned first. */
	@Inject(method = "getEyeHeight", at = @At("HEAD"), cancellable = true)
	private void versionextra$lowerGlidingEyes(final CallbackInfoReturnable<Float> cir) {
		if (this.versionextra$glide.isLow()) {
			cir.setReturnValue(GlideState.LOW_EYES);
		}
	}

	/** Someone who leaves while gliding goes on when they come back. */
	@Inject(method = "writeEntityToNBT", at = @At("RETURN"))
	private void versionextra$saveGlide(final NBTTagCompound tag, final CallbackInfo ci) {
		tag.setBoolean(GLIDING_TAG, Gliding.isGliding((EntityPlayer) (Object) this));
	}

	@Inject(method = "readEntityFromNBT", at = @At("RETURN"))
	private void versionextra$loadGlide(final NBTTagCompound tag, final CallbackInfo ci) {
		Gliding.set((EntityPlayer) (Object) this, tag.getBoolean(GLIDING_TAG));
	}

	/** Lets commands put an elytra on. The game only knows of its own armor. */
	@Inject(method = "replaceItemInInventory", at = @At("HEAD"), cancellable = true)
	private void versionextra$replaceWings(final int slot, final ItemStack stack, final CallbackInfoReturnable<Boolean> cir) {
		if (slot == CHEST_SLOT && stack != null && stack.getItem() instanceof ItemElytra) {
			((EntityPlayer) (Object) this).setCurrentItemOrArmor(Gliding.CHEST_SLOT, stack);
			cir.setReturnValue(true);
		}
	}
}
