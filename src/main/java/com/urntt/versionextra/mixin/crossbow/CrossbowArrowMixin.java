package com.urntt.versionextra.mixin.crossbow;

import com.urntt.versionextra.crossbow.CrossbowArrow;
import com.urntt.versionextra.crossbow.PiercingFlight;
import com.urntt.versionextra.sound.ExtraSounds;
import java.util.Collections;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Arrows out of a crossbow sound different, and may go through entities. */
@Mixin(EntityArrow.class)
public abstract class CrossbowArrowMixin extends Entity implements CrossbowArrow {
	@Unique
	private static final String versionextra$SAVED_PIERCING = "PierceLevel";
	@Unique
	private static final String versionextra$SAVED_CROSSBOW = "ShotFromCrossbow";
	/** The number of a byte that 1.8.9 only uses the first bit of, for whether the arrow is critical. Clients learn of it. */
	@Unique
	private static final int versionextra$DATA = 16;
	@Unique
	private static final int versionextra$MOST_PIERCING = 63;
	/** After how many ticks an arrow can hit who shot it. */
	@Unique
	private static final int versionextra$AWAY_TICKS = 5;

	@Shadow
	private int ticksInAir;
	@Shadow
	private int knockbackStrength;
	/** Until it hits a block. */
	@Unique
	private boolean versionextra$isFromCrossbow;
	@Unique
	private PiercingFlight versionextra$flight;

	private CrossbowArrowMixin(final World world) {
		super(world);
	}

	@Override
	public void versionextra$shootFromCrossbow(final int piercing) {
		this.versionextra$isFromCrossbow = true;
		this.versionextra$setPiercing(piercing);
	}

	@Override
	public int versionextra$piercing() {
		return this.dataWatcher.getWatchableObjectByte(versionextra$DATA) >> 1;
	}

	@Unique
	private void versionextra$setPiercing(final int piercing) {
		int critical = this.dataWatcher.getWatchableObjectByte(versionextra$DATA) & 1;
		this.dataWatcher.updateObject(versionextra$DATA, (byte) (critical | Math.min(piercing, versionextra$MOST_PIERCING) << 1));
	}

	@Inject(method = "onUpdate", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;"
			+ "getEntitiesWithinAABBExcludingEntity(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/AxisAlignedBB;)Ljava/util/List;"))
	private void versionextra$pierce(final CallbackInfo info) {
		if (this.worldObj.isRemote || this.versionextra$piercing() <= 0) {
			return;
		}
		if (this.versionextra$flight == null) {
			this.versionextra$flight = new PiercingFlight((EntityArrow) (Object) this);
		}
		if (this.versionextra$flight.fly(this.versionextra$piercing(), this.knockbackStrength, this.ticksInAir >= versionextra$AWAY_TICKS)) {
			info.cancel();
		}
	}

	/** 1.8.9 has nothing left to hit then. */
	@ModifyVariable(method = "onUpdate", at = @At("STORE"))
	private List<Entity> versionextra$hideTargets(final List<Entity> near) {
		return this.versionextra$piercing() > 0 ? Collections.emptyList() : near;
	}

	@ModifyArg(method = "onUpdate", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/projectile/EntityArrow;playSound(Ljava/lang/String;FF)V"))
	private String versionextra$sound(final String sound) {
		return this.versionextra$isFromCrossbow ? ExtraSounds.CROSSBOW_HIT : sound;
	}

	/** Called once it sticks in a block. If that is gone, it falls as any other arrow. */
	@Inject(method = "onUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/projectile/EntityArrow;setIsCritical(Z)V"))
	private void versionextra$stick(final CallbackInfo info) {
		this.versionextra$isFromCrossbow = false;
		this.versionextra$flight = null;
		if (!this.worldObj.isRemote) {
			this.versionextra$setPiercing(0);
		}
	}

	@Inject(method = "writeEntityToNBT", at = @At("RETURN"))
	private void versionextra$save(final NBTTagCompound tag, final CallbackInfo info) {
		tag.setByte(versionextra$SAVED_PIERCING, (byte) this.versionextra$piercing());
		tag.setBoolean(versionextra$SAVED_CROSSBOW, this.versionextra$isFromCrossbow);
	}

	@Inject(method = "readEntityFromNBT", at = @At("RETURN"))
	private void versionextra$load(final NBTTagCompound tag, final CallbackInfo info) {
		this.versionextra$setPiercing(tag.getByte(versionextra$SAVED_PIERCING));
		this.versionextra$isFromCrossbow = tag.getBoolean(versionextra$SAVED_CROSSBOW);
	}
}
