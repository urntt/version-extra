package com.urntt.versionextra.mixin.combat;

import com.urntt.versionextra.shield.ShieldBlocking;
import com.urntt.versionextra.sound.ExtraSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets a shield take what would hurt its holder ({@code LivingEntity.hurtServer}). */
@Mixin(EntityLivingBase.class)
public abstract class ShieldMixin extends Entity {
	/** How long the holder is safe after a blocked hit counts like after any other. */
	@Unique
	private static final int HURT_TICKS = 10;
	/** What tells clients that someone is hurt. */
	@Unique
	private static final byte HURT = 2;
	@Unique
	private static final int ATTACKER_TICKS = 100;

	@Shadow
	public int maxHurtResistantTime;
	@Shadow
	public int hurtTime;
	@Shadow
	public int maxHurtTime;
	@Shadow
	protected float lastDamage;
	@Shadow
	protected int recentlyHit;
	@Shadow
	protected EntityPlayer attackingPlayer;

	private ShieldMixin(final World world) {
		super(world);
	}

	@Shadow
	public abstract void setRevengeTarget(EntityLivingBase attacker);

	@Shadow
	protected abstract String getHurtSound();

	@Shadow
	protected abstract float getSoundVolume();

	@Shadow
	protected abstract float getSoundPitch();

	/** After fire resistance, and before a helmet softens a falling anvil. */
	@Inject(method = "attackEntityFrom", cancellable = true, at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC, ordinal = 0,
			target = "Lnet/minecraft/util/DamageSource;anvil:Lnet/minecraft/util/DamageSource;"))
	private void versionextra$block(final DamageSource source, final float damage, final CallbackInfoReturnable<Boolean> info) {
		if (!((Object) this instanceof EntityPlayer)) {
			return;
		}
		ShieldBlocking.Result result = ShieldBlocking.block((EntityPlayer) (Object) this, source, damage);
		if (result == ShieldBlocking.Result.NOT_BLOCKED) {
			return;
		}
		info.setReturnValue(false);
		if (this.hurtResistantTime > this.maxHurtResistantTime / 2.0F) {
			return;
		}
		this.lastDamage = 0.0F;
		this.hurtResistantTime = this.maxHurtResistantTime;
		this.maxHurtTime = HURT_TICKS;
		this.hurtTime = HURT_TICKS;
		this.versionextra$rememberAttacker(source.getEntity());
		if (result == ShieldBlocking.Result.BLOCKED) {
			ExtraSounds.play(this, ExtraSounds.SHIELD_BLOCK, 1.0F, ExtraSounds.anyPitch(this));
		} else {
			// The newer game looks at the shield after it broke.
			this.worldObj.setEntityState(this, HURT);
		}
		this.playSound(this.getHurtSound(), this.getSoundVolume(), this.getSoundPitch());
	}

	@Unique
	private void versionextra$rememberAttacker(final Entity attacker) {
		if (attacker instanceof EntityLivingBase) {
			this.setRevengeTarget((EntityLivingBase) attacker);
		}
		if (attacker instanceof EntityPlayer) {
			this.recentlyHit = ATTACKER_TICKS;
			this.attackingPlayer = (EntityPlayer) attacker;
		} else if (attacker instanceof EntityTameable && ((EntityTameable) attacker).isTamed()) {
			this.recentlyHit = ATTACKER_TICKS;
			this.attackingPlayer = null;
		}
	}
}
