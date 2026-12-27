package com.urntt.versionextra.trident;

import com.urntt.versionextra.enchantment.ExtraEnchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.item.ItemStack;

/** The enchantment that hurts what lives in water more. 1.8.9 only tells enchantments what kind of creature is hit, and has none for those. */
public final class Impaling {
	private static final float DAMAGE_PER_LEVEL = 2.5F;

	/** Whom a player is hitting, in the world of this thread. */
	private static final ThreadLocal<Entity> TARGET = new ThreadLocal<>();

	private Impaling() {
	}

	/** Called before a player hits {@code target}. */
	public static void start(final Entity target) {
		TARGET.set(target);
	}

	public static void end() {
		TARGET.remove();
	}

	/** What {@code level} adds to the damage of the hit that is happening, if there is one. */
	public static float bonus(final int level) {
		return livesInWater(TARGET.get()) ? level * DAMAGE_PER_LEVEL : 0.0F;
	}

	/** What {@code trident} adds to its damage when it is thrown at {@code target}. */
	static float bonus(final ItemStack trident, final Entity target) {
		return livesInWater(target) ? ExtraEnchantment.IMPALING.level(trident) * DAMAGE_PER_LEVEL : 0.0F;
	}

	private static boolean livesInWater(final Entity entity) {
		return entity instanceof EntityGuardian || entity instanceof EntitySquid;
	}
}
