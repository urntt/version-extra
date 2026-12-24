package com.urntt.versionextra.glide;

import com.urntt.versionextra.mixin.glide.RocketAccessor;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityFireworkRocket;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A firework rocket that pulls a gliding player along ({@code FireworkRocketEntity} with an entity attached to it). */
public final class GlideRocket extends EntityFireworkRocket implements IEntityAdditionalSpawnData {
	/** How much of the look the pull adds, how fast it makes the player, and how much of the way there it goes in a tick. */
	private static final double PULL = 0.1;
	private static final double PULL_SPEED = 1.5;
	private static final double PULL_CHANGE = 0.5;
	/** The hand is that far to the side of a player who looks ahead. */
	private static final float HAND_ANGLE = 80.0F;
	private static final double HAND_DISTANCE = 0.5;
	private static final double REACH = 5.0;
	private static final float DAMAGE = 5.0F;
	private static final float STAR_DAMAGE = 2.0F;
	private static final float LARGEST_MARGIN = 0.3F;
	private static final byte EXPLOSION = 17;
	private static final int FIREWORKS_DATA = 8;

	private int playerId;
	private EntityPlayer player;

	/** For the game, which then calls {@link #readSpawnData}. */
	public GlideRocket(final World world) {
		super(world);
	}

	public GlideRocket(final World world, final ItemStack stack, final EntityPlayer player) {
		super(world, player.posX, player.posY, player.posZ, stack);
		this.player = player;
		this.playerId = player.getEntityId();
	}

	@Override
	public void writeSpawnData(final ByteBuf buffer) {
		buffer.writeInt(this.playerId);
	}

	@Override
	public void readSpawnData(final ByteBuf buffer) {
		this.playerId = buffer.readInt();
	}

	@Override
	public void onUpdate() {
		this.lastTickPosX = this.posX;
		this.lastTickPosY = this.posY;
		this.lastTickPosZ = this.posZ;
		this.onEntityUpdate();
		if (this.player == null && this.worldObj.isRemote) {
			Entity entity = this.worldObj.getEntityByID(this.playerId);
			this.player = entity instanceof EntityPlayer ? (EntityPlayer) entity : null;
		}
		if (this.player == null) {
			// The world was saved in between.
			if (!this.worldObj.isRemote) {
				this.setDead();
			}
			return;
		}
		this.follow();
		if (!this.worldObj.isRemote && this.hits()) {
			this.explode();
		}
		this.fly();
	}

	/** Pulls the player and stays in their hand. */
	private void follow() {
		Vec3 hand = new Vec3(0.0, 0.0, 0.0);
		if (Gliding.isGliding(this.player)) {
			Vec3 look = this.player.getLookVec();
			this.player.motionX += pull(look.xCoord, this.player.motionX);
			this.player.motionY += pull(look.yCoord, this.player.motionY);
			this.player.motionZ += pull(look.zCoord, this.player.motionZ);
			float angle = (float) Math.toRadians(this.player.rotationYaw + HAND_ANGLE);
			hand = new Vec3(-MathHelper.sin(angle) * HAND_DISTANCE, 0.0, MathHelper.cos(angle) * HAND_DISTANCE);
		}
		this.setPosition(this.player.posX + hand.xCoord, this.player.posY + hand.yCoord, this.player.posZ + hand.zCoord);
		this.motionX = this.player.motionX;
		this.motionY = this.player.motionY;
		this.motionZ = this.player.motionZ;
	}

	private static double pull(final double look, final double motion) {
		return look * PULL + (look * PULL_SPEED - motion) * PULL_CHANGE;
	}

	/** Whether something on the way ends the flight: every entity does, and blocks if there are stars to show. */
	private boolean hits() {
		Vec3 from = this.getPositionVector();
		Vec3 to = from.addVector(this.motionX, this.motionY, this.motionZ);
		MovingObjectPosition block = this.worldObj.rayTraceBlocks(from, to, false, true, false);
		if (block != null) {
			to = block.hitVec;
		}
		float margin = MathHelper.clamp_float((this.ticksExisted - 2) / 20.0F, 0.0F, LARGEST_MARGIN);
		AxisAlignedBB near = this.getEntityBoundingBox().addCoord(this.motionX, this.motionY, this.motionZ).expand(1.0, 1.0, 1.0);
		for (Entity entity : this.worldObj.getEntitiesWithinAABBExcludingEntity(this, near)) {
			if (entity != this.player && entity.canBeCollidedWith()
					&& !(entity instanceof EntityPlayer && ((EntityPlayer) entity).isSpectator())
					&& entity.getEntityBoundingBox().expand(margin, margin, margin).calculateIntercept(from, to) != null) {
				return true;
			}
		}
		return block != null && this.stars() > 0;
	}

	/** What the rocket does by itself. */
	private void fly() {
		RocketAccessor rocket = (RocketAccessor) (Object) this;
		int age = rocket.versionextra$age();
		if (age == 0) {
			this.worldObj.playSoundAtEntity(this, "fireworks.launch", 3.0F, 1.0F);
		}
		rocket.versionextra$setAge(age + 1);
		if (this.worldObj.isRemote) {
			this.worldObj.spawnParticle(EnumParticleTypes.FIREWORKS_SPARK, this.posX, this.posY, this.posZ,
					this.rand.nextGaussian() * 0.05, -this.motionY * 0.5, this.rand.nextGaussian() * 0.05);
		} else if (!this.isDead && age + 1 > rocket.versionextra$lifetime()) {
			this.explode();
		}
	}

	private int stars() {
		ItemStack stack = this.dataWatcher.getWatchableObjectItemStack(FIREWORKS_DATA);
		NBTTagCompound tag = stack == null ? null : stack.getSubCompound("Fireworks", false);
		return tag == null ? 0 : tag.getTagList("Explosions", 10).tagCount();
	}

	private void explode() {
		this.worldObj.setEntityState(this, EXPLOSION);
		this.setDead();
		int stars = this.stars();
		if (stars == 0) {
			return;
		}
		DamageSource source = new EntityDamageSourceIndirect("fireworks", this, this.player).setExplosion();
		float damage = DAMAGE + stars * STAR_DAMAGE;
		this.player.attackEntityFrom(source, damage);
		List<EntityLivingBase> near = this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class,
				this.getEntityBoundingBox().expand(REACH, REACH, REACH));
		for (EntityLivingBase entity : near) {
			double distance = this.getDistanceToEntity(entity);
			if (entity != this.player && distance <= REACH && this.sees(entity)) {
				entity.attackEntityFrom(source, damage * (float) Math.sqrt((REACH - distance) / REACH));
			}
		}
	}

	/** Whether no block is between the rocket and the feet or the middle of {@code entity}. */
	private boolean sees(final EntityLivingBase entity) {
		for (double part = 0.0; part < 1.0; part += 0.5) {
			Vec3 place = new Vec3(entity.posX, entity.posY + entity.height * part, entity.posZ);
			if (this.worldObj.rayTraceBlocks(this.getPositionVector(), place, false, true, false) == null) {
				return true;
			}
		}
		return false;
	}

	/** Only its sparks are seen. */
	@SideOnly(Side.CLIENT)
	@Override
	public boolean isInRangeToRenderDist(final double distance) {
		return false;
	}
}
