package com.urntt.versionextra.spear;

import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.potion.Potion;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * The motion that the newer game's server has for a player. It never hears of the one that the player's client has, so it only knows of
 * jumps and of what it did to them itself, and lets that slowly fade. Whenever it throws a player, that takes the place of the client's:
 * it stops a fall, and adds up if it happens again soon.
 */
public final class Momentum {
	private static final double LEFT_EACH_TICK = 0.98;
	private static final double JUMP = 0.42F;
	private static final double JUMP_PER_LEVEL = 0.1F;
	private static final double SPRINT_JUMP = 0.2;
	/** An entity equals others with its number, so this compares identities. */
	private static final Map<EntityPlayer, Vec3> ALL = new MapMaker().weakKeys().makeMap();

	private Momentum() {
	}

	/** Adds {@code push}, which the client of {@code player} hears of in another way. Called on the server. */
	public static void add(final EntityPlayer player, final Vec3 push) {
		ALL.merge(player, push, Vec3::add);
	}

	/** Lets {@code player} move with all that they have now, and {@code push}. */
	static void launch(final EntityPlayerMP player, final Vec3 push) {
		add(player, push);
		Vec3 motion = ALL.get(player);
		player.playerNetServerHandler.sendPacket(
				new S12PacketEntityVelocity(player.getEntityId(), motion.xCoord, motion.yCoord, motion.zCoord));
	}

	/** Watches what players do on the server. */
	public static final class Clock {
		@SubscribeEvent
		public void onPlayerTick(final TickEvent.PlayerTickEvent event) {
			if (event.phase == TickEvent.Phase.START && !event.player.worldObj.isRemote) {
				ALL.computeIfPresent(event.player,
						(player, motion) -> new Vec3(motion.xCoord * LEFT_EACH_TICK, motion.yCoord * LEFT_EACH_TICK, motion.zCoord * LEFT_EACH_TICK));
			}
		}

		@SubscribeEvent
		public void onJump(final LivingEvent.LivingJumpEvent event) {
			if (!(event.entityLiving instanceof EntityPlayer) || event.entityLiving.worldObj.isRemote) {
				return;
			}
			EntityPlayer player = (EntityPlayer) event.entityLiving;
			double jump = JUMP;
			if (player.isPotionActive(Potion.jump)) {
				jump += JUMP_PER_LEVEL * (player.getActivePotionEffect(Potion.jump).getAmplifier() + 1);
			}
			Vec3 motion = ALL.getOrDefault(player, new Vec3(0.0, 0.0, 0.0));
			float yaw = (float) Math.toRadians(player.rotationYaw);
			double ahead = player.isSprinting() ? SPRINT_JUMP : 0.0;
			ALL.put(player, new Vec3(motion.xCoord - MathHelper.sin(yaw) * ahead, Math.max(motion.yCoord, jump),
					motion.zCoord + MathHelper.cos(yaw) * ahead));
		}
	}
}
