package com.urntt.versionextra.mixin.netherite;

import com.urntt.versionextra.netherite.LavaFloating;
import com.urntt.versionextra.netherite.Netherite;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps dropped netherite from burning, and lets it float on lava ({@code ItemEntity.tick}). */
@Mixin(EntityItem.class)
public abstract class FireproofItemMixin extends Entity {
	private FireproofItemMixin(final World world) {
		super(world);
	}

	@Shadow
	public abstract ItemStack getEntityItem();

	@Inject(method = "onUpdate", at = @At("HEAD"))
	private void versionextra$becomeFireproof(final CallbackInfo ci) {
		this.isImmuneToFire = Netherite.isFireproof(this.getEntityItem());
	}

	@Inject(method = "attackEntityFrom", at = @At("HEAD"), cancellable = true)
	private void versionextra$resistFire(final DamageSource source, final float amount, final CallbackInfoReturnable<Boolean> cir) {
		if (source.isFireDamage() && Netherite.isFireproof(this.getEntityItem())) {
			cir.setReturnValue(false);
		}
	}

	/** Lava lifts what lies in it instead of gravity pulling it down. */
	@ModifyConstant(method = "onUpdate", constant = @Constant(doubleValue = LavaFloating.GRAVITY))
	private double versionextra$floatOnLava(final double gravity) {
		return this.isImmuneToFire ? LavaFloating.gravity(this, gravity) : gravity;
	}

	/** Vanilla throws items that are in lava around, with a hiss. */
	@Redirect(method = "onUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getMaterial()Lnet/minecraft/block/material/Material;"))
	private Material versionextra$stayCalm(final Block block) {
		return this.isImmuneToFire ? Material.air : block.getMaterial();
	}
}
