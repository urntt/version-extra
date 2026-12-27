package com.urntt.versionextra.mace;

import com.urntt.versionextra.enchantment.ExtraEnchantment;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;

/** Lets armor help less against a mace with that enchantment, however the armor is calculated ({@code CombatRules}). */
public final class Breach {
	/** Which part of all damage each level gets back from the armor. */
	private static final float PART = 0.15F;

	private Breach() {
	}

	/** What the armor leaves of {@code damage}, of which it would have left {@code reduced}. */
	public static float pierce(final DamageSource source, final float damage, final float reduced) {
		int level = source.getSourceOfDamage() instanceof EntityLivingBase
				? ExtraEnchantment.BREACH.level(((EntityLivingBase) source.getSourceOfDamage()).getHeldItem()) : 0;
		return level == 0 ? reduced : Math.max(Math.min(reduced + damage * PART * level, damage), reduced);
	}
}
