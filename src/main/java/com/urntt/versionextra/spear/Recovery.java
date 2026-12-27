package com.urntt.versionextra.spear;

import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * How long ago each player last stabbed, or took something else into their hand. Spears are the only weapons of the newer game that
 * cannot attack before they have recovered ({@code Player.cannotAttackWithItem}), so they cannot do so here either, although 1.8.9
 * lets every other weapon attack at any time.
 */
public final class Recovery {
	private static final double TICKS_PER_SECOND = 20.0;
	/** What each level of Haste adds to the speed and of Mining Fatigue takes away. */
	private static final double EFFECT = 0.1F;
	/** An attack counts the tick it happens in by half. */
	private static final float ATTACK_PART = 0.5F;
	/** An entity equals others with its number, on either side, so this compares identities. */
	private static final Map<EntityPlayer, Recovery> ALL = new MapMaker().weakKeys().makeMap();

	private int ticks;
	private Item held;

	private Recovery() {
	}

	private static Recovery of(final EntityPlayer player) {
		return ALL.computeIfAbsent(player, any -> new Recovery());
	}

	/** Whether {@code player} can stab with a spear of this {@code kind}, now or in {@code tolerance} ticks. */
	static boolean isOver(final EntityPlayer player, final SpearKind kind, final int tolerance) {
		return (of(player).ticks + tolerance) / needed(player, kind) >= 1.0F;
	}

	/** How strong a stab is right now, from 0 to 1. */
	static float strength(final EntityPlayer player, final SpearKind kind) {
		return Math.min((of(player).ticks + ATTACK_PART) / needed(player, kind), 1.0F);
	}

	/** Called on both sides after a stab. */
	static void restart(final EntityPlayer player) {
		of(player).ticks = 0;
	}

	/** How many ticks it takes, rounded as in the newer game, where a copper spear needs one more for that. */
	private static float needed(final EntityPlayer player, final SpearKind kind) {
		double speed = 1.0F / kind.stabSeconds();
		if (player.isPotionActive(Potion.digSpeed)) {
			speed *= 1.0 + EFFECT * (player.getActivePotionEffect(Potion.digSpeed).getAmplifier() + 1);
		}
		if (player.isPotionActive(Potion.digSlowdown)) {
			speed *= Math.max(1.0 - EFFECT * (player.getActivePotionEffect(Potion.digSlowdown).getAmplifier() + 1), 0.0);
		}
		return (float) (1.0 / speed * TICKS_PER_SECOND);
	}

	/** Lets the time pass. */
	public static final class Clock {
		@SubscribeEvent
		public void onPlayerTick(final TickEvent.PlayerTickEvent event) {
			if (event.phase != TickEvent.Phase.END) {
				return;
			}
			Recovery recovery = of(event.player);
			recovery.ticks++;
			ItemStack stack = event.player.inventory.getCurrentItem();
			Item item = stack == null ? null : stack.getItem();
			if (item != recovery.held) {
				recovery.held = item;
				recovery.ticks = 0;
			}
		}
	}
}
