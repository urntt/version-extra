package com.urntt.versionextra.mixin.mace;

import com.urntt.versionextra.mace.Smash;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** What a player's fall adds to a hit with a mace: see {@link Smash}. */
@Mixin(EntityPlayer.class)
public abstract class MaceAttackMixin {
	/** After the damage of the player and their weapon is known, and before a critical hit raises it. */
	@ModifyVariable(method = "attackTargetEntityWithCurrentItem", ordinal = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/enchantment/EnchantmentHelper;getKnockbackModifier(Lnet/minecraft/entity/EntityLivingBase;)I"))
	private float versionextra$addFall(final float damage) {
		return damage + Smash.bonus((EntityPlayer) (Object) this);
	}

	@ModifyArg(method = "attackTargetEntityWithCurrentItem", index = 0,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z"))
	private DamageSource versionextra$nameSmash(final DamageSource source) {
		return Smash.isNext((EntityPlayer) (Object) this) ? new EntityDamageSource(Smash.DAMAGE, (Entity) (Object) this) : source;
	}
}
