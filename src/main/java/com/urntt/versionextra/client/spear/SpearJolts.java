package com.urntt.versionextra.client.spear;

import com.google.common.collect.MapMaker;
import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.spear.ItemSpear;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** The jolt that goes through a spear someone holds out when it hits something ({@code LivingEntity.onKineticHit}). */
public final class SpearJolts {
	private static final int TICKS = 10;
	private static final float SIZE = 0.4F;
	/** When the last one started. An entity equals others with its number, so this compares identities. */
	private static final Map<Entity, Long> STARTS = new MapMaker().weakKeys().makeMap();

	private SpearJolts() {
	}

	/** Called when the spear of {@code holder} hit something. */
	public static void start(final Entity holder) {
		if (!(holder instanceof EntityPlayer)) {
			return;
		}
		long now = holder.worldObj.getTotalWorldTime();
		Long last = STARTS.get(holder);
		if (last != null && now - last <= TICKS) {
			return;
		}
		STARTS.put(holder, now);
		ItemStack spear = Hands.get().used((EntityPlayer) holder);
		if (holder == Minecraft.getMinecraft().thePlayer && ItemSpear.isSpear(spear)) {
			holder.playSound(ItemSpear.kind(spear).hitSound(), 1.0F, 1.0F);
		}
	}

	/** How far the spear of {@code holder} is pushed back. */
	static float of(final Entity holder, final float partialTicks) {
		Long start = STARTS.get(holder);
		if (start == null) {
			return 0.0F;
		}
		float ticks = holder.worldObj.getTotalWorldTime() - start + partialTicks;
		return SIZE * (Easing.outQuart(Easing.progress(ticks, 1.0F, 3.0F)) - Easing.inOutSine(Easing.progress(ticks, 3.0F, TICKS)));
	}
}
