package com.urntt.versionextra.mixin.netherite;

import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.netherite.ItemNetheriteHorseArmor;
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

/** Lets horses wear netherite armor, as the next kind after the three of vanilla. */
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
	private static void versionextra$addNetherite(final CallbackInfo ci) {
		horseArmorTextures = ArrayUtils.add(horseArmorTextures, ItemNetheriteHorseArmor.INDEX, ItemNetheriteHorseArmor.TEXTURE);
		HORSE_ARMOR_TEXTURES_ABBR = ArrayUtils.add(HORSE_ARMOR_TEXTURES_ABBR, ItemNetheriteHorseArmor.INDEX, ItemNetheriteHorseArmor.TEXTURE_NAME);
		armorValues = ArrayUtils.add(armorValues, ItemNetheriteHorseArmor.INDEX, ItemNetheriteHorseArmor.POINTS);
	}

	@Inject(method = "isArmorItem", at = @At("HEAD"), cancellable = true)
	private static void versionextra$isNetheriteArmor(final Item item, final CallbackInfoReturnable<Boolean> cir) {
		if (item == ExtraItems.NETHERITE_HORSE_ARMOR) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "getHorseArmorIndex", at = @At("HEAD"), cancellable = true)
	private void versionextra$netheriteIndex(final ItemStack stack, final CallbackInfoReturnable<Integer> cir) {
		if (stack != null && stack.getItem() == ExtraItems.NETHERITE_HORSE_ARMOR) {
			cir.setReturnValue(ItemNetheriteHorseArmor.INDEX);
		}
	}

	/** A click with it opens the horse's window, as with the others. */
	@Inject(method = "interact", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/passive/EntityHorse;canWearArmor()Z"), cancellable = true)
	private void versionextra$clickWithNetheriteArmor(final EntityPlayer player, final CallbackInfoReturnable<Boolean> cir) {
		ItemStack held = player.getCurrentEquippedItem();
		if (held == null || held.getItem() != ExtraItems.NETHERITE_HORSE_ARMOR || !this.canWearArmor()) {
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
