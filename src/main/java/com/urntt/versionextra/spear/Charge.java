package com.urntt.versionextra.spear;

import com.google.common.collect.MapMaker;
import com.urntt.versionextra.network.ExtraNetwork;
import com.urntt.versionextra.network.SpearHitMessage;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

/**
 * A spear that its holder holds out while they move ({@code KineticWeapon}). It hits everyone it touches, the harder the faster they
 * run into each other. At first it also throws riders off, a bit longer it pushes, and in the end it only hurts.
 */
public final class Charge {
	private static final double TICKS_PER_SECOND = 20.0;
	/** For how many ticks someone is safe after the spear touched them. */
	private static final int SAFE_TICKS = 10;
	/** When the spear that each player holds touched someone last. An entity equals others with its number, so this compares identities. */
	private static final Map<EntityPlayer, Map<Entity, Long>> TOUCHED = new MapMaker().weakKeys().makeMap();

	private Charge() {
	}

	/** Called on the server when {@code player} holds one out. */
	static void start(final EntityPlayer player) {
		TOUCHED.put(player, new WeakHashMap<>());
	}

	/** Called on the server in each tick in which {@code player} holds {@code spear} out, after {@code used} ticks. */
	static void tick(final EntityPlayer player, final ItemStack spear, final int used) {
		SpearKind kind = ItemSpear.kind(spear);
		int ticks = used - kind.delay();
		if (ticks < 0) {
			return;
		}
		Vec3 look = Reach.look(player);
		double speed = speed(player, look);
		float own = (float) player.getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue();
		boolean hitAny = false;
		for (Entity target : Reach.touched(player)) {
			Entity whole = SpearHit.whole(target);
			if (!touch(player, whole)) {
				continue;
			}
			double faster = Math.max(0.0, speed - speed(whole, look));
			boolean unseats = ticks <= kind.unseating() && speed >= kind.unseatingSpeed();
			boolean pushes = ticks <= kind.pushing() && speed >= SpearKind.PUSHING_SPEED;
			boolean hurts = ticks <= kind.hurting() && faster >= SpearKind.HURTING_SPEED;
			if (unseats || pushes || hurts) {
				float damage = own + MathHelper.floor_double(faster * kind.damagePerSpeed());
				hitAny |= SpearHit.ofCharge(player, spear, damage, hurts, pushes, unseats).strike(target);
			}
		}
		if (hitAny) {
			ExtraNetwork.sendToViewers(player, new SpearHitMessage(player.getEntityId()));
		}
	}

	/** Remembers that the spear touches {@code target}, unless it did so a moment ago. */
	private static boolean touch(final EntityPlayer player, final Entity target) {
		Map<Entity, Long> touched = TOUCHED.computeIfAbsent(player, any -> new WeakHashMap<>());
		long now = player.worldObj.getTotalWorldTime();
		Long last = touched.get(target);
		if (last != null && now - last < SAFE_TICKS) {
			return false;
		}
		touched.put(target, now);
		return true;
	}

	/** How many blocks a second {@code entity} moves in the direction of {@code look}. */
	private static double speed(final Entity entity, final Vec3 look) {
		return KnownMotion.of(entity).dotProduct(look) * TICKS_PER_SECOND;
	}
}
