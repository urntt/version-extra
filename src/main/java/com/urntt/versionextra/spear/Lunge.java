package com.urntt.versionextra.spear;

import com.urntt.versionextra.enchantment.ExtraEnchantment;
import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.sound.ExtraSounds;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;

/** The enchantment that throws whoever stabs with a spear ahead ({@code enchantment/lunge.json}). */
final class Lunge {
	/** Too hungry players cannot do it, as they cannot sprint. */
	private static final int LEAST_FOOD = 7;
	private static final double SPEED_PER_LEVEL = 0.458F;
	private static final float EXHAUSTION_PER_LEVEL = 4.0F;
	private static final String[] SOUNDS = {ExtraSounds.SPEAR_LUNGE_1, ExtraSounds.SPEAR_LUNGE_2, ExtraSounds.SPEAR_LUNGE_3};

	private Lunge() {
	}

	/** Called on the server after {@code player} stabbed with {@code spear}. */
	static void start(final EntityPlayerMP player, final ItemStack spear) {
		int level = spear.stackSize <= 0 ? 0 : ExtraEnchantment.LUNGE.level(spear);
		boolean isFed = player.capabilities.isCreativeMode || player.getFoodStats().getFoodLevel() >= LEAST_FOOD;
		if (level <= 0 || !isFed || player.isRiding() || player.isInWater() || Gliding.isGliding(player)) {
			return;
		}
		spear.damageItem(1, player);
		if (spear.stackSize <= 0) {
			player.destroyCurrentEquippedItem();
		}
		player.addExhaustion(EXHAUSTION_PER_LEVEL * level);
		Vec3 look = Reach.look(player);
		Momentum.launch(player, new Vec3(look.xCoord * SPEED_PER_LEVEL * level, 0.0, look.zCoord * SPEED_PER_LEVEL * level));
		ExtraSounds.play(player, SOUNDS[Math.min(level, SOUNDS.length) - 1], 1.0F, 1.0F);
	}
}
