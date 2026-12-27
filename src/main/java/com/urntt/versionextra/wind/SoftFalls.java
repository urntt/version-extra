package com.urntt.versionextra.wind;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.glide.Gliding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MathHelper;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Players whom a wind charge pushed only fall as deep as from where they were then, until they land
 * ({@code LivingEntity.currentImpulseImpactPos}). A world keeps it with the player.
 */
public final class SoftFalls {
	private static final String SAVED = VersionExtraMod.MOD_ID + ":soft_fall";
	private static final String SAVED_HEIGHT = "y";
	private static final String SAVED_TICKS = "ticks";
	private static final int COMPOUND = 10;
	/** Whoever is pushed on the ground still touches it for a moment, which must not count as landing. */
	private static final int TICKS = 40;
	private static final float SAFE_DISTANCE = 3.0F;

	/** Lets {@code player} fall from at most the height {@code y}. */
	public static void start(final EntityPlayerMP player, final double y) {
		NBTTagCompound fall = new NBTTagCompound();
		fall.setDouble(SAVED_HEIGHT, y);
		fall.setInteger(SAVED_TICKS, TICKS);
		player.getEntityData().setTag(SAVED, fall);
	}

	/** Lets it end as soon as {@code player} touches the ground. */
	public static void stopWaiting(final EntityPlayerMP player) {
		if (isActive(player)) {
			of(player).setInteger(SAVED_TICKS, 0);
		}
	}

	public static boolean isActive(final EntityPlayer player) {
		return player.getEntityData().hasKey(SAVED, COMPOUND);
	}

	/** From which height {@code player}, for whom it is active, falls. */
	public static double height(final EntityPlayer player) {
		return of(player).getDouble(SAVED_HEIGHT);
	}

	private static NBTTagCompound of(final EntityPlayer player) {
		return player.getEntityData().getCompoundTag(SAVED);
	}

	public static void end(final EntityPlayer player) {
		player.getEntityData().removeTag(SAVED);
	}

	private static void endUnlessWaiting(final EntityPlayer player) {
		if (isActive(player) && of(player).getInteger(SAVED_TICKS) == 0) {
			end(player);
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onFall(final LivingFallEvent event) {
		if (!(event.entityLiving instanceof EntityPlayerMP) || !isActive((EntityPlayer) event.entityLiving)) {
			return;
		}
		EntityPlayer player = (EntityPlayer) event.entityLiving;
		float distance = (float) Math.max(Math.min(event.distance, height(player) - player.posY), 0.0);
		event.distance = distance;
		PotionEffect jump = player.getActivePotionEffect(Potion.jump);
		float safe = SAFE_DISTANCE + (jump == null ? 0.0F : jump.getAmplifier() + 1.0F);
		if (distance == 0.0F || MathHelper.ceiling_float_int((distance - safe) * event.damageMultiplier) > 0) {
			end(player);
		} else {
			endUnlessWaiting(player);
		}
	}

	/** At the start of a tick, players are where their clients told. Then the server moves them itself, and may land them too early. */
	@SubscribeEvent
	public void onPlayerTick(final TickEvent.PlayerTickEvent event) {
		EntityPlayer player = event.player;
		if (event.phase != TickEvent.Phase.START || player.worldObj.isRemote || !isActive(player)) {
			return;
		}
		NBTTagCompound fall = of(player);
		fall.setInteger(SAVED_TICKS, Math.max(fall.getInteger(SAVED_TICKS) - 1, 0));
		if (player.capabilities.isCreativeMode) {
			end(player);
		} else if (player.onGround || player.isInWater() || player.isInLava() || player.isOnLadder() || player.isSpectator() || Gliding.isGliding(player)) {
			endUnlessWaiting(player);
		}
	}

	/** Any other explosion lets the player fall as deep as they do, once they have touched the ground. */
	@SubscribeEvent
	public void onExplosion(final ExplosionEvent.Detonate event) {
		for (Entity entity : event.getAffectedEntities()) {
			if (entity instanceof EntityPlayerMP) {
				stopWaiting((EntityPlayerMP) entity);
			}
		}
	}

	@SubscribeEvent
	public void onTeleport(final EnderTeleportEvent event) {
		if (event.entityLiving instanceof EntityPlayerMP) {
			end((EntityPlayer) event.entityLiving);
		}
	}
}
