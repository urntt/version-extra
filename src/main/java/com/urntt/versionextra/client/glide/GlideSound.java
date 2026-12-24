package com.urntt.versionextra.client.glide;

import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.sound.ExtraSounds;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The wind that a gliding player hears, louder the faster they are ({@code ElytraOnPlayerSoundInstance}). */
@SideOnly(Side.CLIENT)
public final class GlideSound extends MovingSound {
	private static final float FIRST_VOLUME = 0.1F;
	/** The wind stays silent for this long, and gets to its volume in the same time again. */
	private static final int SILENT_TICKS = 20;
	private static final double LOUD_SPEED = 4.0;
	private static final double STILL = 1.0E-7;
	/** Above this volume, the pitch rises too. */
	private static final float HIGH_VOLUME = 0.8F;

	private final EntityPlayerSP player;
	private int ticks;

	public GlideSound(final EntityPlayerSP player) {
		super(new ResourceLocation(ExtraSounds.ELYTRA_FLYING));
		this.player = player;
		this.repeat = true;
		this.repeatDelay = 0;
		this.volume = FIRST_VOLUME;
	}

	@Override
	public void update() {
		this.ticks++;
		if (this.player.isDead || this.ticks > SILENT_TICKS && !Gliding.isGliding(this.player)) {
			this.donePlaying = true;
			return;
		}
		this.xPosF = (float) this.player.posX;
		this.yPosF = (float) this.player.posY;
		this.zPosF = (float) this.player.posZ;
		double speed = this.player.motionX * this.player.motionX + this.player.motionY * this.player.motionY
				+ this.player.motionZ * this.player.motionZ;
		float loudness = speed < STILL ? 0.0F : (float) Math.min(speed / LOUD_SPEED, 1.0);
		this.volume = loudness * MathHelper.clamp_float((float) (this.ticks - SILENT_TICKS) / SILENT_TICKS, 0.0F, 1.0F);
		this.pitch = this.volume > HIGH_VOLUME ? 1.0F + (this.volume - HIGH_VOLUME) : 1.0F;
	}
}
