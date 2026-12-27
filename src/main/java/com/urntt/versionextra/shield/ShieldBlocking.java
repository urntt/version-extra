package com.urntt.versionextra.shield;

import com.google.common.collect.ImmutableSet;
import com.urntt.versionextra.cooldown.Cooldowns;
import com.urntt.versionextra.crossbow.CrossbowArrow;
import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.hand.ItemUse;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.network.BrokenItemMessage;
import com.urntt.versionextra.network.ExtraNetwork;
import com.urntt.versionextra.sound.ExtraSounds;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

/**
 * Lets players block attacks from the front with a shield ({@code LivingEntity.applyItemBlocking}). Everything here happens
 * on the server.
 */
public final class ShieldBlocking {
	/** How long the shield has to be up before it blocks. */
	private static final int DELAY_TICKS = 5;
	/** How long an axe keeps the player from raising it again. */
	private static final int DISABLED_TICKS = 100;
	/** The least damage that wears the shield. */
	private static final float WEARING_DAMAGE = 3.0F;
	/** Half of the angle that it covers. */
	private static final double COVERED_ANGLE = (float) (Math.PI / 180.0) * 90.0F;
	private static final float BREAK_VOLUME = 0.8F;
	/** The types of damage that no shield stops, besides that which goes through armor, even if someone caused it. */
	private static final Set<String> UNBLOCKABLE = ImmutableSet.of(DamageSource.anvil.damageType, DamageSource.cactus.damageType,
			DamageSource.inFire.damageType, DamageSource.lava.damageType, DamageSource.lightningBolt.damageType);

	/** Where the attack that is going on comes from, if the game does not tell in its damage. */
	private static Vec3 origin;
	private static boolean blocked;

	private ShieldBlocking() {
	}

	/** What happened to an attack. */
	public enum Result {
		NOT_BLOCKED,
		BLOCKED,
		/** And that broke the shield. */
		BLOCKED_LAST
	}

	/** Whether {@code stack} is a shield. */
	public static boolean isShield(final ItemStack stack) {
		return stack != null && stack.getItem() == ExtraItems.SHIELD;
	}

	/**
	 * Called before an attack whose damage does not tell everything about it, on the server.
	 *
	 * @param from where the attack comes from, or {@code null} if its damage tells
	 */
	public static void startAttack(final Vec3 from) {
		origin = from;
		blocked = false;
	}

	/** Called after such an attack. Answers with whether a shield blocked it. */
	public static boolean endAttack() {
		origin = null;
		return blocked;
	}

	/** Called for every attack on {@code player} that would hurt them. */
	public static Result block(final EntityPlayer player, final DamageSource source, final float damage) {
		blocked = false;
		ItemStack shield = ItemUse.stack(player);
		if (damage <= 0.0F || !isShield(shield) || shield.getMaxItemUseDuration() - ItemUse.remainingTicks(player) < DELAY_TICKS
				|| source.isUnblockable() || UNBLOCKABLE.contains(source.damageType) || goesThrough(source.getSourceOfDamage())) {
			return Result.NOT_BLOCKED;
		}
		if (!isInFront(player, source)) {
			return Result.NOT_BLOCKED;
		}
		blocked = true;
		if (wear(player, shield, damage)) {
			return Result.BLOCKED_LAST;
		}
		Entity attacker = source.getSourceOfDamage();
		if (!source.isProjectile() && attacker instanceof EntityLivingBase && holdsAxe((EntityLivingBase) attacker)) {
			Cooldowns.start(player, shield.getItem(), DISABLED_TICKS);
			player.stopUsingItem();
			ExtraSounds.play(player, ExtraSounds.SHIELD_BREAK, BREAK_VOLUME, ExtraSounds.anyPitch(player));
		}
		return Result.BLOCKED;
	}

	/** Whether it is an arrow that goes through entities, which no shield stops. */
	private static boolean goesThrough(final Entity attacker) {
		return attacker instanceof CrossbowArrow && ((CrossbowArrow) attacker).versionextra$piercing() > 0;
	}

	private static boolean holdsAxe(final EntityLivingBase attacker) {
		return attacker.getHeldItem() != null && attacker.getHeldItem().getItem() instanceof ItemAxe;
	}

	private static boolean isInFront(final EntityPlayer player, final DamageSource source) {
		Entity attacker = source.getSourceOfDamage();
		if (origin == null && attacker == null) {
			return false;
		}
		Vec3 from = origin == null ? attacker.getPositionVector() : origin;
		Vec3 way = new Vec3(from.xCoord - player.posX, 0.0, from.zCoord - player.posZ).normalize();
		float yaw = -player.rotationYawHead * (float) (Math.PI / 180.0);
		double along = way.xCoord * MathHelper.sin(yaw) + way.zCoord * MathHelper.cos(yaw);
		// Rounding can make it larger than 1.
		return Math.acos(Math.min(1.0, along)) <= COVERED_ANGLE;
	}

	/** Wears {@code shield} as much as it blocks, unless the player is in creative mode. Answers with whether it broke. */
	private static boolean wear(final EntityPlayer player, final ItemStack shield, final float damage) {
		if (player.capabilities.isCreativeMode || damage < WEARING_DAMAGE
				|| !shield.attemptDamageItem(MathHelper.floor_float(1.0F + damage), player.getRNG())) {
			return false;
		}
		ExtraNetwork.sendToViewers(player, new BrokenItemMessage(player, shield));
		player.triggerAchievement(StatList.objectBreakStats[Item.getIdFromItem(shield.getItem())]);
		shield.stackSize = 0;
		Hands.get().emptyUsed(player);
		player.clearItemInUse();
		return true;
	}
}
