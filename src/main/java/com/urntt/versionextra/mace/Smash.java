package com.urntt.versionextra.mace;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.enchantment.ExtraEnchantment;
import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.network.ExtraNetwork;
import com.urntt.versionextra.network.SmashMessage;
import com.urntt.versionextra.sound.ExtraSounds;
import com.urntt.versionextra.wind.SoftFalls;
import com.urntt.versionextra.wind.WindBurst;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** A hit with a mace by someone who falls ({@code MaceItem}). */
public final class Smash {
	/** What kills someone this way, which says so in the chat. */
	public static final String DAMAGE = "mace_smash";
	private static final String LANDING = VersionExtraMod.MOD_ID + ":smash_landing";
	private static final float LEAST_FALL = 1.5F;
	/** From here on, it sounds heavier and pushes twice as hard. */
	private static final float HEAVY_FALL = 5.0F;
	private static final double REACH = 3.5;
	private static final float PUSH = 0.7F;
	private static final double HOVER = 0.01F;
	private static final float DENSITY = 0.5F;
	private static final float WIND_RADIUS = 3.5F;
	private static final float[] WIND_STRENGTHS = {1.2F, 1.75F, 2.2F};
	private static final float WIND_VOLUME = 4.0F;
	private static final double SEEN = 64.0;
	private static final float LANDING_PARTICLES = 50.0F;
	private static final float MOST_LANDING_PARTICLES = 200.0F;

	/** Whether {@code attacker} falls deep enough. */
	public static boolean isPossible(final EntityLivingBase attacker) {
		return attacker.fallDistance > LEAST_FALL && !(attacker instanceof EntityPlayer && Gliding.isGliding((EntityPlayer) attacker));
	}

	/** Whether the next hit of {@code attacker} is one. */
	public static boolean isNext(final EntityLivingBase attacker) {
		return attacker.getHeldItem() != null && attacker.getHeldItem().getItem() instanceof ItemMace && isPossible(attacker);
	}

	/** What {@code attacker}'s fall adds to the damage of the mace that they hold: less for each further block. */
	public static float bonus(final EntityLivingBase attacker) {
		if (!isNext(attacker)) {
			return 0.0F;
		}
		float fall = attacker.fallDistance;
		float damage = fall <= 3.0F ? 4.0F * fall : fall <= 8.0F ? 12.0F + 2.0F * (fall - 3.0F) : 22.0F + fall - 8.0F;
		return damage + ExtraEnchantment.DENSITY.level(attacker.getHeldItem()) * DENSITY * fall;
	}

	/** Ends the fall of {@code attacker} and pushes away whoever is around {@code target}, who was hurt. */
	static void strike(final EntityPlayerMP attacker, final ItemStack mace, final EntityLivingBase target) {
		boolean isHeavy = attacker.fallDistance > HEAVY_FALL;
		attacker.motionY = HOVER;
		boolean fellBefore = SoftFalls.isActive(attacker) && SoftFalls.height(attacker) <= attacker.posY;
		SoftFalls.start(attacker, fellBefore ? SoftFalls.height(attacker) : attacker.posY);
		attacker.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(attacker));
		if (target.onGround) {
			attacker.getEntityData().setBoolean(LANDING, true);
		}
		ExtraSounds.play(attacker, !target.onGround ? ExtraSounds.MACE_SMASH_AIR : isHeavy ? ExtraSounds.MACE_SMASH_GROUND_HEAVY
				: ExtraSounds.MACE_SMASH_GROUND, 1.0F, 1.0F);
		showDust(target);
		pushOthers(attacker, target, isHeavy ? 2.0F : 1.0F);
		int wind = ExtraEnchantment.WIND_BURST.level(mace);
		if (wind > 0 && !attacker.capabilities.isFlying) {
			new WindBurst(attacker.worldObj, null, null, attacker.getPositionVector(), WIND_RADIUS).strength(windStrength(wind))
					.start(ExtraSounds.WIND_CHARGE_BURST, WIND_VOLUME);
		}
		attacker.fallDistance = 0.0F;
	}

	private static float windStrength(final int level) {
		return level <= WIND_STRENGTHS.length ? WIND_STRENGTHS[level - 1] : 1.5F + 0.35F * (level - 1);
	}

	/** Dust of the block that {@code target} stands on. */
	private static void showDust(final EntityLivingBase target) {
		BlockPos ground = new BlockPos(target.posX, target.posY - 1.0E-5, target.posZ);
		for (EntityPlayer player : target.worldObj.playerEntities) {
			if (player.getDistanceSq(ground) < SEEN * SEEN) {
				ExtraNetwork.send((EntityPlayerMP) player, new SmashMessage(ground));
			}
		}
	}

	private static void pushOthers(final EntityPlayerMP attacker, final EntityLivingBase target, final float times) {
		for (EntityLivingBase near : target.worldObj.getEntitiesWithinAABB(EntityLivingBase.class,
				target.getEntityBoundingBox().expand(REACH, REACH, REACH), near -> near != attacker && near != target && isPushed(near, attacker, target))) {
			Vec3 way = near.getPositionVector().subtract(target.getPositionVector());
			double power = (REACH - way.lengthVector()) * PUSH * times
					* (1.0 - near.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue());
			if (power > 0.0) {
				Vec3 direction = way.normalize();
				near.addVelocity(direction.xCoord * power, PUSH, direction.zCoord * power);
				near.velocityChanged = true;
			}
		}
	}

	private static boolean isPushed(final EntityLivingBase near, final EntityPlayer attacker, final EntityLivingBase target) {
		if (near instanceof EntityPlayer) {
			EntityPlayer player = (EntityPlayer) near;
			if (player.isSpectator() || player.capabilities.isCreativeMode && player.capabilities.isFlying) {
				return false;
			}
		}
		boolean isTargetsPet = near instanceof EntityTameable && ((EntityTameable) near).isTamed() && ((EntityTameable) near).getOwner() == target;
		boolean isMarker = near instanceof EntityArmorStand && ((EntityArmorStand) near).hasMarker();
		return !attacker.isOnSameTeam(near) && !isTargetsPet && !isMarker && target.getDistanceSqToEntity(near) <= REACH * REACH;
	}

	/** Whoever hit someone on the ground raises more dust where they land. */
	@SubscribeEvent
	public void onFall(final LivingFallEvent event) {
		EntityLivingBase entity = event.entityLiving;
		if (!(entity instanceof EntityPlayerMP) || !entity.getEntityData().getBoolean(LANDING)) {
			return;
		}
		entity.getEntityData().removeTag(LANDING);
		BlockPos ground = new BlockPos(entity.posX, entity.posY - 0.2, entity.posZ);
		IBlockState state = entity.worldObj.getBlockState(ground);
		((WorldServer) entity.worldObj).spawnParticle(EnumParticleTypes.BLOCK_DUST, ground.getX() + 0.5, ground.getY() + 1.0, ground.getZ() + 0.5,
				(int) MathHelper.clamp_float(LANDING_PARTICLES * event.distance, 0.0F, MOST_LANDING_PARTICLES), 0.3, 0.3, 0.3, 0.15,
				Block.getStateId(state));
	}
}
