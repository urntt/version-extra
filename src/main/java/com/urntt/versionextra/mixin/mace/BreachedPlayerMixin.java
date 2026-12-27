package com.urntt.versionextra.mixin.mace;

import com.urntt.versionextra.mace.Breach;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The armor of players who are hit with a mace: see {@link Breach}. */
@Mixin(EntityPlayer.class)
public abstract class BreachedPlayerMixin {
	/** The hit that the armor is calculated for. */
	@Unique
	private DamageSource versionextra$source;
	@Unique
	private float versionextra$damage;

	/** The game takes the armor out of the inventory once nothing else changes the damage. */
	@Inject(method = "damageEntity", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/entity/player/EntityPlayer;inventory:Lnet/minecraft/entity/player/InventoryPlayer;"))
	private void versionextra$beforeArmor(final DamageSource source, final float damage, final CallbackInfo ci) {
		this.versionextra$source = source;
		this.versionextra$damage = damage;
	}

	@ModifyVariable(method = "damageEntity", argsOnly = true, ordinal = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/player/EntityPlayer;applyPotionDamageCalculations(Lnet/minecraft/util/DamageSource;F)F"))
	private float versionextra$breach(final float reduced) {
		return Breach.pierce(this.versionextra$source, this.versionextra$damage, reduced);
	}
}
