package com.urntt.versionextra.cooldown;

import com.google.common.collect.MapMaker;
import com.urntt.versionextra.network.CooldownMessage;
import com.urntt.versionextra.network.ExtraNetwork;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** How long a player cannot use kinds of items ({@code ItemCooldowns}). The player's client knows it too. */
public final class Cooldowns {
	/** An entity equals others with its number, on either side, so this compares identities. */
	private static final Map<EntityPlayer, Cooldowns> ALL = new MapMaker().weakKeys().makeMap();

	private final Map<Item, Cooldown> cooldowns = new HashMap<>();
	private int now;

	private Cooldowns() {
	}

	/** Those of {@code player}, or none if they never had to wait for an item. */
	private static Cooldowns of(final EntityPlayer player) {
		return ALL.get(player);
	}

	public static boolean isActive(final EntityPlayer player, final Item item) {
		return remaining(player, item, 0.0F) > 0.0F;
	}

	/** Which part of the time is still left, from 1 to 0. */
	public static float remaining(final EntityPlayer player, final Item item, final float partialTicks) {
		Cooldowns own = of(player);
		Cooldown cooldown = own == null ? null : own.cooldowns.get(item);
		if (cooldown == null) {
			return 0.0F;
		}
		float left = (cooldown.end - (own.now + partialTicks)) / (cooldown.end - cooldown.start);
		return Math.max(0.0F, Math.min(1.0F, left));
	}

	/** Lets {@code player} not use {@code item} for {@code ticks}. */
	public static void start(final EntityPlayer player, final Item item, final int ticks) {
		ALL.putIfAbsent(player, new Cooldowns());
		Cooldowns own = of(player);
		own.cooldowns.put(item, new Cooldown(own.now, own.now + ticks));
		if (player instanceof EntityPlayerMP) {
			ExtraNetwork.send((EntityPlayerMP) player, new CooldownMessage(item, ticks));
		}
	}

	private void tick() {
		this.now++;
		this.cooldowns.values().removeIf(cooldown -> cooldown.end <= this.now);
	}

	/** Lets the time of the cooldowns pass. */
	public static final class Clock {
		@SubscribeEvent
		public void onPlayerTick(final TickEvent.PlayerTickEvent event) {
			Cooldowns own = of(event.player);
			if (event.phase == TickEvent.Phase.END && own != null) {
				own.tick();
			}
		}
	}

	private static final class Cooldown {
		private final int start;
		private final int end;

		private Cooldown(final int start, final int end) {
			this.start = start;
			this.end = end;
		}
	}
}
