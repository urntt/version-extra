package com.urntt.versionextra.glide;

import com.urntt.versionextra.mixin.glide.RocketAccessor;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import com.urntt.versionextra.projectile.Flight;
import com.urntt.versionextra.projectile.HurtingRocket;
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
public final class GlideRocket extends HurtingRocket implements IEntityAdditionalSpawnData {
	/** How much of the look the pull adds, how fast it makes the player, and how much of the way there it goes in a tick. */
	private static final double PULL = 0.1;
	private static final double PULL_SPEED = 1.5;
	private static final double PULL_CHANGE = 0.5;
	/** The hand is that far to the side of a player who looks ahead. */
	private static final float HAND_ANGLE = 80.0F;
	private static final double HAND_DISTANCE = 0.5;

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
		MovingObjectPosition target = Flight.findTarget(this, entity -> entity != this.player);
		if (target != null) {
			this.hit(target);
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

	@Override
	protected EntityLivingBase shooter() {
		return this.player;
	}

	@Override
	protected EntityLivingBase pulled() {
		return this.player;
	}

	/** Only its sparks are seen. */
	@SideOnly(Side.CLIENT)
	@Override
	public boolean isInRangeToRenderDist(final double distance) {
		return false;
	}
}
