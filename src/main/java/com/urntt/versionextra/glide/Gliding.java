package com.urntt.versionextra.glide;

import com.urntt.versionextra.item.ItemElytra;
import com.urntt.versionextra.mixin.entity.EntityAccessor;
import net.minecraft.block.BlockVine;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

/**
 * Gliding with an elytra, by the newer game's rules ({@code LivingEntity.travelFallFlying} and {@code updateFallFlying}). As
 * walking, a client moves its own player, and the server does the same for itself to know about walls.
 */
public final class Gliding {
	/** The shared flag of gliding players has the newer game's number. 1.8.9 has no use for it. */
	private static final int FLAG = 7;
	/** The game counts someone's equipment from the held item and the feet on. */
	public static final int CHEST_SLOT = 3;
	private static final double GRAVITY = 0.08;
	private static final double SLOW_GRAVITY = 0.01;
	/** How much of the gravity level wings take away. */
	private static final double LIFT = 0.75;
	/** How much of the way down turns into speed ahead. */
	private static final double DIVING = 0.1;
	/** How much of the speed ahead turns into height when looking up, and how much higher that brings. */
	private static final double CLIMBING = 0.04;
	private static final double CLIMBING_HEIGHT = 3.2;
	/** How much of the way towards the look the movement turns in a tick. */
	private static final double TURNING = 0.1;
	private static final double DRAG = 0.99F;
	private static final double DRAG_UP = 0.98F;
	/** Someone who falls slower than this only takes the damage of a short fall. */
	private static final double SLOW_FALL = -0.5;
	private static final int WEAR_TICKS = 20;
	private static final double WALL_DAMAGE = 10.0;
	private static final double WALL_HARMLESS = 3.0;
	private static final int BIG_FALL = 4;
	private static final DamageSource WALL = new DamageSource("flyIntoWall").setDamageBypassesArmor();
	private static final ResourceLocation LEVITATION = new ResourceLocation("levitation");
	private static final ResourceLocation SLOW_FALLING = new ResourceLocation("slow_falling");

	private Gliding() {
	}

	public static boolean isGliding(final Entity entity) {
		return entity instanceof EntityPlayer && ((EntityAccessor) entity).versionextra$flag(FLAG);
	}

	/** What {@code player} wears on the chest, or {@code null}. */
	public static ItemStack chest(final EntityPlayer player) {
		return player.getEquipmentInSlot(CHEST_SLOT);
	}

	/** Spreads the wings of {@code player}, unless they cannot glide. */
	public static boolean start(final EntityPlayer player) {
		if (isGliding(player) || !canGlide(player) || player.isInWater() || player.isInLava()) {
			return false;
		}
		set(player, true);
		return true;
	}

	/** Tells the client of {@code player} that they do not glide, even if it only thinks so. */
	public static void refuse(final EntityPlayer player) {
		set(player, true);
		set(player, false);
	}

	private static boolean canGlide(final EntityPlayer player) {
		return !player.capabilities.isFlying && !player.onGround && !player.isRiding() && !has(player, LEVITATION)
				&& ItemElytra.isUsable(chest(player));
	}

	/** Lets {@code player} glide or not, without asking whether they can. */
	public static void set(final EntityPlayer player, final boolean isGliding) {
		((EntityAccessor) player).versionextra$setFlag(FLAG, isGliding);
	}

	/** Whether {@code player} has an effect that version-forge adds. */
	private static boolean has(final EntityPlayer player, final ResourceLocation name) {
		Potion effect = Potion.getPotionFromResourceLocation(name.toString());
		return effect != null && player.isPotionActive(effect);
	}

	/** How far {@code player} moves in a tick. A client only knows it of its own player and has to watch the others. */
	static Vec3 movement(final EntityPlayer player) {
		return player.isServerWorld() ? new Vec3(player.motionX, player.motionY, player.motionZ)
				: new Vec3(player.posX - player.prevPosX, player.posY - player.prevPosY, player.posZ - player.prevPosZ);
	}

	/** Moves {@code player} for a tick if they glide, instead of the game. */
	public static boolean travel(final EntityPlayer player) {
		if (!isGliding(player)) {
			return false;
		}
		if (player.motionY > SLOW_FALL && player.fallDistance > 1.0F) {
			player.fallDistance = 1.0F;
		}
		if (!player.worldObj.isRemote && !wear(player)) {
			set(player, false);
			return false;
		}
		if (player.isInWater() || player.isInLava()) {
			return false;
		}
		if (player.isOnLadder() && !isInVines(player)) {
			set(player, false);
			return false;
		}
		double speed = speed(player);
		steer(player);
		player.moveEntity(player.motionX, player.motionY, player.motionZ);
		if (!player.worldObj.isRemote && player.isCollidedHorizontally) {
			hitWall(player, (float) ((speed - speed(player)) * WALL_DAMAGE - WALL_HARMLESS));
		}
		return true;
	}

	/** Whether {@code player} can go on. Every second takes one use of the wings. */
	private static boolean wear(final EntityPlayer player) {
		if (!canGlide(player)) {
			return false;
		}
		if ((((GlidingPlayer) player).versionextra$glide().ticks() + 1) % WEAR_TICKS == 0) {
			chest(player).damageItem(1, player);
		}
		return true;
	}

	private static boolean isInVines(final EntityPlayer player) {
		return player.worldObj.getBlockState(new BlockPos(player.posX, player.getEntityBoundingBox().minY, player.posZ))
				.getBlock() instanceof BlockVine;
	}

	private static double speed(final EntityPlayer player) {
		return Math.sqrt(player.motionX * player.motionX + player.motionZ * player.motionZ);
	}

	private static void steer(final EntityPlayer player) {
		Vec3 look = player.getLookVec();
		float pitch = (float) Math.toRadians(player.rotationPitch);
		double ahead = Math.sqrt(look.xCoord * look.xCoord + look.zCoord * look.zCoord);
		double speed = speed(player);
		double lift = Math.cos(pitch) * Math.cos(pitch);
		double gravity = player.motionY <= 0.0 && has(player, SLOW_FALLING) ? SLOW_GRAVITY : GRAVITY;
		player.motionY += gravity * (lift * LIFT - 1.0);
		if (ahead > 0.0) {
			double x = look.xCoord / ahead;
			double z = look.zCoord / ahead;
			if (player.motionY < 0.0) {
				double won = player.motionY * -DIVING * lift;
				push(player, x * won, won, z * won);
			}
			if (pitch < 0.0F) {
				double lost = speed * -MathHelper.sin(pitch) * CLIMBING;
				push(player, -x * lost, lost * CLIMBING_HEIGHT, -z * lost);
			}
			push(player, (x * speed - player.motionX) * TURNING, 0.0, (z * speed - player.motionZ) * TURNING);
		}
		player.motionX *= DRAG;
		player.motionY *= DRAG_UP;
		player.motionZ *= DRAG;
	}

	private static void push(final EntityPlayer player, final double x, final double y, final double z) {
		player.motionX += x;
		player.motionY += y;
		player.motionZ += z;
	}

	private static void hitWall(final EntityPlayer player, final float damage) {
		if (damage > 0.0F) {
			player.playSound((int) damage > BIG_FALL ? "game.player.hurt.fall.big" : "game.player.hurt.fall.small", 1.0F, 1.0F);
			player.attackEntityFrom(WALL, damage);
		}
	}
}
