package com.urntt.versionextra.trident;

import com.google.common.collect.MapMaker;
import com.urntt.versionextra.mixin.entity.EntityAccessor;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Players whom Riptide throws through the air ({@code LivingEntity.checkAutoSpinAttack}). They hit whomever they touch, and lie as low
 * as someone who glides. A client moves its own player, and learns from the server for how long it lasts.
 */
public final class SpinAttack {
	/** One of the flags that the server and the clients share, which 1.8.9 has no use for. */
	private static final int FLAG = 2;
	private static final int TICKS = 20;
	private static final double DAMAGE = 8.0;
	private static final float STRENGTH = 1.5F;
	private static final float STRENGTH_PER_LEVEL = 0.75F;
	/** Whoever starts from the ground is lifted first. */
	private static final double LIFT = 1.1999999F;
	private static final double THROWN_BACK = -0.2;
	private static final UUID DAMAGE_ID = UUID.fromString("2f0e0f5c-7d0b-4f0c-9d8e-5f3f0c1b7a62");
	/** An operation that multiplies what all others came to. */
	private static final int TIMES = 2;

	/** An entity equals others with its number, on either side, so this compares identities. */
	private static final Map<EntityPlayer, SpinAttack> ALL = new MapMaker().weakKeys().makeMap();

	private int ticks = TICKS;
	/** Where the player was when the tick started. */
	private AxisAlignedBB start;

	private SpinAttack(final AxisAlignedBB start) {
		this.start = start;
	}

	/** Whether {@code entity} is thrown right now. */
	public static boolean isActive(final Entity entity) {
		return entity instanceof EntityPlayer && ((EntityAccessor) entity).versionextra$flag(FLAG);
	}

	/** Throws {@code player} to where they look, on the server and on their own client. */
	static void start(final EntityPlayer player, final int riptide) {
		float strength = STRENGTH + STRENGTH_PER_LEVEL * (riptide - 1);
		float yaw = (float) Math.toRadians(player.rotationYaw);
		float pitch = (float) Math.toRadians(player.rotationPitch);
		player.addVelocity(-MathHelper.sin(yaw) * MathHelper.cos(pitch) * strength, -MathHelper.sin(pitch) * strength,
				MathHelper.cos(yaw) * MathHelper.cos(pitch) * strength);
		ALL.put(player, new SpinAttack(player.getEntityBoundingBox()));
		if (!player.worldObj.isRemote) {
			((EntityAccessor) player).versionextra$setFlag(FLAG, true);
		}
		if (player.onGround) {
			player.moveEntity(0.0, LIFT, 0.0);
		}
	}

	private void tick(final EntityPlayer player) {
		this.ticks--;
		List<Entity> touched = player.worldObj.getEntitiesWithinAABBExcludingEntity(player, this.start.union(player.getEntityBoundingBox()));
		for (Entity entity : touched) {
			if (entity instanceof EntityLivingBase) {
				hit(player, (EntityLivingBase) entity);
				this.ticks = 0;
				player.motionX *= THROWN_BACK;
				player.motionY *= THROWN_BACK;
				player.motionZ *= THROWN_BACK;
				break;
			}
		}
		if (touched.isEmpty() && player.isCollidedHorizontally) {
			this.ticks = 0;
		}
		if (this.ticks <= 0) {
			ALL.remove(player);
			if (!player.worldObj.isRemote) {
				((EntityAccessor) player).versionextra$setFlag(FLAG, false);
			}
		}
	}

	/** An attack whose damage does not depend on what {@code player} holds, nor on effects. */
	private static void hit(final EntityPlayer player, final EntityLivingBase target) {
		IAttributeInstance damage = player.getEntityAttribute(SharedMonsterAttributes.attackDamage);
		double own = damage.getAttributeValue();
		AttributeModifier change = own > 0.0 ? new AttributeModifier(DAMAGE_ID, "Riptide", DAMAGE / own - 1.0, TIMES).setSaved(false) : null;
		if (change != null) {
			damage.applyModifier(change);
		}
		player.attackTargetEntityWithCurrentItem(target);
		if (change != null) {
			damage.removeModifier(change);
		}
	}

	/** Lets the time of the attacks pass. */
	public static final class Clock {
		@SubscribeEvent
		public void onPlayerTick(final TickEvent.PlayerTickEvent event) {
			SpinAttack attack = ALL.get(event.player);
			if (attack == null) {
				return;
			}
			if (event.phase == TickEvent.Phase.START) {
				attack.start = event.player.getEntityBoundingBox();
			} else {
				attack.tick(event.player);
			}
		}
	}
}
