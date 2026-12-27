package com.urntt.versionextra.mixin.horse;

import com.urntt.versionextra.horse.HorseArmor;
import com.urntt.versionextra.horse.ItemHorseArmor;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.apache.commons.lang3.ArrayUtils;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets horses wear the kinds of armor of {@link HorseArmor}, which come after the three of vanilla. */
@Mixin(EntityHorse.class)
public abstract class HorseArmorMixin {
	@Shadow
	@Final
	@Mutable
	private static String[] horseArmorTextures;
	@Shadow
	@Final
	@Mutable
	private static String[] HORSE_ARMOR_TEXTURES_ABBR;
	@Shadow
	@Final
	@Mutable
	private static int[] armorValues;

	@Shadow
	public abstract boolean canWearArmor();

	@Shadow
	public abstract boolean isTame();

	@Shadow
	public abstract void openGUI(EntityPlayer player);

	@Shadow
	public abstract void makeHorseRearWithSound();

	@Inject(method = "<clinit>", at = @At("RETURN"))
	private static void versionextra$addKinds(final CallbackInfo ci) {
		for (HorseArmor kind : HorseArmor.values()) {
			horseArmorTextures = ArrayUtils.add(horseArmorTextures, kind.index(), kind.texture());
			HORSE_ARMOR_TEXTURES_ABBR = ArrayUtils.add(HORSE_ARMOR_TEXTURES_ABBR, kind.index(), kind.textureName());
			armorValues = ArrayUtils.add(armorValues, kind.index(), kind.points());
		}
	}

	@Inject(method = "isArmorItem", at = @At("HEAD"), cancellable = true)
	private static void versionextra$isNewerArmor(final Item item, final CallbackInfoReturnable<Boolean> cir) {
		if (item instanceof ItemHorseArmor) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "getHorseArmorIndex", at = @At("HEAD"), cancellable = true)
	private void versionextra$newerIndex(final ItemStack stack, final CallbackInfoReturnable<Integer> cir) {
		if (stack != null && stack.getItem() instanceof ItemHorseArmor) {
			cir.setReturnValue(((ItemHorseArmor) stack.getItem()).kind().index());
		}
	}

	/** A click with it opens the horse's window, as with the others. */
	@Inject(method = "interact", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/passive/EntityHorse;canWearArmor()Z"), cancellable = true)
	private void versionextra$clickWithNewerArmor(final EntityPlayer player, final CallbackInfoReturnable<Boolean> cir) {
		ItemStack held = player.getCurrentEquippedItem();
		if (held == null || !(held.getItem() instanceof ItemHorseArmor) || !this.canWearArmor()) {
			return;
		}
		if (this.isTame()) {
			this.openGUI(player);
		} else {
			this.makeHorseRearWithSound();
		}
		cir.setReturnValue(true);
	}
}
