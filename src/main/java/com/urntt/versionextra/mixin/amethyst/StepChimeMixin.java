package com.urntt.versionextra.mixin.amethyst;

import com.urntt.versionextra.amethyst.BlockAmethyst;
import com.urntt.versionextra.sound.ExtraSounds;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Amethyst chimes under those who walk on it, louder and higher the longer they do. */
@Mixin(Entity.class)
public abstract class StepChimeMixin {
	/** At most one chime in so many ticks. */
	@Unique
	private static final int versionextra$PAUSE = 20;
	@Unique
	private static final double versionextra$FADING = 0.997;
	@Unique
	private static final float versionextra$GROWTH = 0.07F;
	@Unique
	private static final float versionextra$LOWEST_PITCH = 0.5F;
	@Unique
	private static final float versionextra$LOWEST_VOLUME = 0.1F;
	@Unique
	private static final float versionextra$STRENGTH = 1.2F;

	@Shadow
	public int ticksExisted;
	@Shadow
	protected Random rand;

	@Unique
	private float versionextra$intensity;
	@Unique
	private int versionextra$lastChime;

	@ModifyArg(method = "moveEntity", index = 1, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/Entity;playStepSound(Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/Block;)V"))
	private Block versionextra$chime(final Block floor) {
		int passed = this.ticksExisted - this.versionextra$lastChime;
		if (floor instanceof BlockAmethyst && passed >= versionextra$PAUSE) {
			this.versionextra$intensity = Math.min(1.0F, this.versionextra$intensity * (float) Math.pow(versionextra$FADING, passed)
					+ versionextra$GROWTH);
			((Entity) (Object) this).playSound(ExtraSounds.AMETHYST_CHIME,
					versionextra$LOWEST_VOLUME + this.versionextra$intensity * versionextra$STRENGTH,
					versionextra$LOWEST_PITCH + this.versionextra$intensity * this.rand.nextFloat() * versionextra$STRENGTH);
			this.versionextra$lastChime = this.ticksExisted;
		}
		return floor;
	}
}
