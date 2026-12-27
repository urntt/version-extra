package com.urntt.versionextra.effect;

import com.urntt.versionextra.mixin.effect.SlimeAccessor;
import com.urntt.versionextra.sound.ExtraSounds;
import com.urntt.versionextra.wind.WindBurst;
import java.util.LinkedHashSet;
import java.util.Random;
import java.util.Set;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntitySilverfish;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** What happens when someone with an {@link ExtraEffect} dies or is hurt ({@code MobEffect.onMobRemoved} and {@code onMobHurt}). */
public final class EffectEvents {
	private static final float LEAST_RADIUS = 3.0F;
	private static final float MORE_RADIUS = 2.0F;
	private static final float BURST_VOLUME = 4.0F;
	private static final int WEB_TRIES = 15;
	private static final int LEAST_WEBS = 2;
	private static final int PARTICLES = 10;
	private static final int SLIMES = 2;
	private static final int SLIME_SIZE = 2;
	private static final double SLIMES_NEAR = 2.0;
	private static final String CRAMMING = "maxEntityCramming";
	private static final int DEFAULT_CRAMMING = 24;
	private static final float INFESTATION = 0.1F;
	private static final float SILVERFISH_SPEED = 0.3F;
	private static final float SILVERFISH_RISE = 1.5F;

	/** Called on the server when {@code entity}, which is dead, is about to leave the world. */
	public static void onRemoved(final EntityLivingBase entity) {
		if (entity.worldObj.isRemote) {
			return;
		}
		if (entity.isPotionActive(ExtraEffect.WIND_CHARGED)) {
			new WindBurst(entity.worldObj, entity, entity, new Vec3(entity.posX, entity.posY + entity.height / 2.0F, entity.posZ),
					LEAST_RADIUS + entity.getRNG().nextFloat() * MORE_RADIUS).start(ExtraSounds.WIND_BURST, BURST_VOLUME);
		}
		if (entity.isPotionActive(ExtraEffect.WEAVING)
				&& (entity instanceof EntityPlayer || entity.worldObj.getGameRules().getBoolean("mobGriefing"))) {
			weave(entity.worldObj, entity.getRNG(), new BlockPos(entity));
		}
		if (entity.isPotionActive(ExtraEffect.OOZING)) {
			ooze(entity);
		}
		// It only happens once, even if the player comes back before their body is gone.
		ExtraEffect.all().forEach(effect -> entity.removePotionEffect(effect.id));
	}

	/** Leaves two or three cobwebs on the ground around {@code center}. */
	private static void weave(final World world, final Random random, final BlockPos center) {
		Set<BlockPos> places = new LinkedHashSet<>();
		int count = LEAST_WEBS + random.nextInt(2);
		for (int attempt = 0; attempt < WEB_TRIES && places.size() < count; attempt++) {
			BlockPos place = center.add(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
			if (world.getBlockState(place).getBlock().isReplaceable(world, place) && world.isSideSolid(place.down(), EnumFacing.UP)) {
				places.add(place);
			}
		}
		for (BlockPos place : places) {
			world.setBlockState(place, Blocks.web.getDefaultState());
			for (int particle = 0; particle < PARTICLES; particle++) {
				((WorldServer) world).spawnParticle(EnumParticleTypes.EXPLOSION_NORMAL, place.getX() + random.nextDouble(),
						place.getY() + random.nextDouble(), place.getZ() + random.nextDouble(), 1, 0.0, 0.0, 0.0, 0.02);
			}
			world.playSoundEffect(place.getX() + 0.5, place.getY() + 0.5, place.getZ() + 0.5, ExtraSounds.COBWEB_PLACE, 1.0F,
					(random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F);
		}
	}

	/** Leaves two slimes, unless there are too many already. */
	private static void ooze(final EntityLivingBase entity) {
		World world = entity.worldObj;
		GameRules rules = world.getGameRules();
		int most = rules.hasRule(CRAMMING) ? rules.getInt(CRAMMING) : DEFAULT_CRAMMING;
		int near = world.getEntitiesWithinAABB(EntitySlime.class, entity.getEntityBoundingBox().expand(SLIMES_NEAR, SLIMES_NEAR, SLIMES_NEAR),
				slime -> slime != entity && !slime.isDead && !(slime instanceof EntityMagmaCube)).size();
		int count = most < 1 ? SLIMES : MathHelper.clamp_int(most - near, 0, SLIMES);
		for (int number = 0; number < count; number++) {
			EntitySlime slime = new EntitySlime(world);
			((SlimeAccessor) slime).versionextra$setSize(SLIME_SIZE);
			slime.setLocationAndAngles(entity.posX, entity.posY + 0.5, entity.posZ, world.rand.nextFloat() * 360.0F, 0.0F);
			world.spawnEntityInWorld(slime);
		}
	}

	/** Called on the server when {@code entity} was hurt. Sometimes silverfish jump out of who is infested. */
	public static void onHurt(final EntityLivingBase entity) {
		if (!entity.isPotionActive(ExtraEffect.INFESTED) || entity.getRNG().nextFloat() > INFESTATION) {
			return;
		}
		int count = 1 + entity.getRNG().nextInt(2);
		for (int number = 0; number < count; number++) {
			World world = entity.worldObj;
			EntitySilverfish silverfish = new EntitySilverfish(world);
			float yaw = (float) Math.toRadians(entity.rotationYaw + (entity.getRNG().nextFloat() - 0.5F) * 180.0F);
			float pitch = (float) Math.toRadians(entity.rotationPitch);
			silverfish.setLocationAndAngles(entity.posX, entity.posY + entity.height / 2.0, entity.posZ, world.rand.nextFloat() * 360.0F, 0.0F);
			silverfish.motionX = -MathHelper.sin(yaw) * MathHelper.cos(pitch) * SILVERFISH_SPEED;
			silverfish.motionY = -MathHelper.sin(pitch) * SILVERFISH_SPEED * SILVERFISH_RISE;
			silverfish.motionZ = MathHelper.cos(yaw) * MathHelper.cos(pitch) * SILVERFISH_SPEED;
			world.spawnEntityInWorld(silverfish);
			silverfish.playSound("mob.silverfish.hit", 1.0F, 1.0F);
		}
	}

	/** Players can come back before their body is gone. */
	@SubscribeEvent
	public void onRespawn(final PlayerEvent.Clone event) {
		if (event.wasDeath) {
			onRemoved(event.original);
		}
	}
}
