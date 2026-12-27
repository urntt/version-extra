package com.urntt.versionextra.spear;

import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.wind.EntityWindCharge;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.stats.StatList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;

/**
 * What a spear does to someone it hits ({@code Player.stabAttack}): it can hurt them, push them, and throw them off what they ride,
 * and does each of them also without the others.
 */
final class SpearHit {
	/** What the game calls it when it tells how someone died. */
	private static final String DAMAGE = "spear";
	private static final float EXHAUSTION = 0.1F;
	/** How weak an attack is at first, and how much of its strength it has to gain. */
	private static final float WEAKEST = 0.2F;
	private static final float GAINED = 0.8F;
	/** What pushes those whom 1.8.9 does not let anyone push otherwise, and lifts everyone who is pushed further by the enchantment. */
	private static final double PUSH = 0.4;
	private static final double PUSH_PER_LEVEL = 0.5;
	private static final double LIFT = 0.1;
	private static final double SLOWED = 0.6;
	private static final int FIRE_SECONDS_PER_LEVEL = 4;
	private static final float STAT_SCALE = 10.0F;

	private final EntityPlayer player;
	private final ItemStack spear;
	private final float damage;
	/** How strong the enchantments that add to the damage are. */
	private final float strength;
	private boolean hurts = true;
	private boolean pushes = true;
	private boolean unseats;

	private SpearHit(final EntityPlayer player, final ItemStack spear, final float damage, final float strength) {
		this.player = player;
		this.spear = spear;
		this.damage = damage;
		this.strength = strength;
	}

	/** One of a stab with the {@code strength} that {@link Recovery} tells. */
	static SpearHit ofStab(final EntityPlayer player, final ItemStack spear, final float damage, final float strength) {
		return new SpearHit(player, spear, damage * (WEAKEST + strength * strength * GAINED), strength);
	}

	/** One of a spear that is held out, and does what it is fast enough for. */
	static SpearHit ofCharge(final EntityPlayer player, final ItemStack spear, final float damage, final boolean hurts, final boolean pushes,
			final boolean unseats) {
		SpearHit hit = new SpearHit(player, spear, damage, 1.0F);
		hit.hurts = hurts;
		hit.pushes = pushes;
		hit.unseats = unseats;
		return hit;
	}

	/** The whole that {@code target} is a part of, which is only something else for dragons. */
	static Entity whole(final Entity target) {
		Object dragon = target instanceof EntityDragonPart ? ((EntityDragonPart) target).entityDragonObj : null;
		return dragon instanceof Entity ? (Entity) dragon : target;
	}

	/** Hits {@code target}, unless the spear broke. Answers with whether that did anything. */
	boolean strike(final Entity target) {
		if (this.spear.stackSize <= 0 || !target.canAttackWithItem() || target.hitByEntity(this.player)
				|| MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(this.player, target))) {
			return false;
		}
		if (this.pushes && (target instanceof EntityFireball || target instanceof EntityWindCharge)) {
			return target.attackEntityFrom(DamageSource.causePlayerDamage(this.player), 1.0F);
		}
		EntityLivingBase victim = whole(target) instanceof EntityLivingBase ? (EntityLivingBase) whole(target) : null;
		float bonus = this.strength * EnchantmentHelper.getModifierForCreature(this.spear,
				victim == null ? EnumCreatureAttribute.UNDEFINED : victim.getCreatureAttribute());
		float health = victim == null ? 0.0F : victim.getHealth();
		boolean isHurt = this.hurts && this.hurt(target, this.damage + bonus, victim != null);
		if (this.pushes) {
			this.push(target);
		}
		boolean isUnseated = this.unseats && target.ridingEntity != null;
		if (isUnseated) {
			target.mountEntity(null);
		}
		if (!isHurt && !this.pushes && !isUnseated) {
			return false;
		}
		if (bonus > 0.0F) {
			this.player.onEnchantmentCritical(target);
		}
		this.player.setLastAttacker(target);
		if (victim != null) {
			this.finish(target, victim, isHurt);
			this.player.addStat(StatList.damageDealtStat, Math.round((health - victim.getHealth()) * STAT_SCALE));
		}
		this.player.addExhaustion(EXHAUSTION);
		return true;
	}

	/** Being hurt by a spear does not push. Whoever burns already when they die drops cooked food. */
	private boolean hurt(final Entity target, final float amount, final boolean isAlive) {
		boolean ignites = isAlive && this.level(Enchantment.fireAspect) > 0 && !target.isBurning();
		if (ignites) {
			target.setFire(1);
		}
		double motionX = target.motionX;
		double motionY = target.motionY;
		double motionZ = target.motionZ;
		boolean wasChanged = target.velocityChanged;
		boolean wasAirBorne = target.isAirBorne;
		boolean isHurt = target.attackEntityFrom(new EntityDamageSource(DAMAGE, this.player), amount);
		target.motionX = motionX;
		target.motionY = motionY;
		target.motionZ = motionZ;
		target.velocityChanged = wasChanged;
		target.isAirBorne = wasAirBorne;
		if (ignites && !isHurt) {
			target.extinguish();
		}
		return isHurt;
	}

	/** Pushes as 1.8.9's attacks do, but always away from where the player looks. */
	private void push(final Entity target) {
		double motionX = target.motionX;
		double motionY = target.motionY;
		double motionZ = target.motionZ;
		float yaw = (float) Math.toRadians(this.player.rotationYaw);
		double aheadX = -MathHelper.sin(yaw);
		double aheadZ = MathHelper.cos(yaw);
		if (target instanceof EntityLivingBase) {
			((EntityLivingBase) target).knockBack(this.player, this.damage, -aheadX, -aheadZ);
		} else {
			target.addVelocity(aheadX * PUSH, LIFT, aheadZ * PUSH);
		}
		int level = this.level(Enchantment.knockback);
		if (level > 0) {
			target.addVelocity(aheadX * level * PUSH_PER_LEVEL, LIFT, aheadZ * level * PUSH_PER_LEVEL);
		}
		target.velocityChanged = true;
		if (target instanceof EntityPlayerMP && ((EntityPlayerMP) target).playerNetServerHandler != null) {
			// Only their own client moves a player.
			((EntityPlayerMP) target).playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(target));
			target.velocityChanged = false;
			target.motionX = motionX;
			target.motionY = motionY;
			target.motionZ = motionZ;
		}
		this.player.motionX *= SLOWED;
		this.player.motionZ *= SLOWED;
		this.player.setSprinting(false);
	}

	private void finish(final Entity target, final EntityLivingBase victim, final boolean isHurt) {
		if (isHurt) {
			EnchantmentHelper.applyThornEnchantments(victim, this.player);
			EnchantmentHelper.applyArthropodEnchantments(this.player, target);
			int fire = this.level(Enchantment.fireAspect);
			if (fire > 0) {
				target.setFire(fire * FIRE_SECONDS_PER_LEVEL);
			}
		}
		this.spear.hitEntity(victim, this.player);
		if (this.spear.stackSize <= 0) {
			if (this.player.getHeldItem() == this.spear) {
				this.player.destroyCurrentEquippedItem();
			} else {
				Hands.get().emptyUsed(this.player);
			}
		}
	}

	private int level(final Enchantment enchantment) {
		return EnchantmentHelper.getEnchantmentLevel(enchantment.effectId, this.spear);
	}
}
