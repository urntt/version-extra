package com.urntt.versionextra.client.totem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The green and yellow sparks around someone whom a totem saved ({@code TotemParticle} and {@code TrackingEmitter}). */
@SideOnly(Side.CLIENT)
final class TotemParticles {
	private static final int TICKS = 30;
	private static final int TRIES = 16;
	/** What is not drawn itself has this layer. */
	private static final int NO_LAYER = 3;
	/** The sparks of fireworks, from the largest to the smallest. */
	private static final int FIRST_ICON = 160;
	private static final int ICONS = 8;
	private static final float SIZE = 0.75F;
	private static final int SHORTEST_LIFE = 60;
	private static final int LONGER_LIFE = 12;
	private static final double FALLING = 0.05;
	private static final double DRAG = 0.6F;
	private static final double GROUND_DRAG = 0.7F;
	private static final int FULL_LIGHT = 0xF000F0;

	private TotemParticles() {
	}

	static void start(final Entity entity) {
		Minecraft.getMinecraft().effectRenderer.addEffect(new Source(entity));
	}

	/** Emits sparks around an entity for a while. */
	private static final class Source extends EntityFX {
		private final Entity entity;

		private Source(final Entity entity) {
			super(entity.worldObj, entity.posX, entity.posY, entity.posZ);
			this.entity = entity;
			this.particleMaxAge = TICKS;
		}

		@Override
		public void onUpdate() {
			for (int count = 0; count < TRIES; count++) {
				double x = this.rand.nextFloat() * 2.0F - 1.0F;
				double y = this.rand.nextFloat() * 2.0F - 1.0F;
				double z = this.rand.nextFloat() * 2.0F - 1.0F;
				if (x * x + y * y + z * z <= 1.0) {
					Minecraft.getMinecraft().effectRenderer.addEffect(new Spark(this.worldObj,
							this.entity.posX + x / 4.0 * this.entity.width,
							this.entity.posY + (0.5 + y / 4.0) * this.entity.height,
							this.entity.posZ + z / 4.0 * this.entity.width, x, y + 0.2, z));
				}
			}
			if (++this.particleAge >= this.particleMaxAge) {
				this.setDead();
			}
		}

		@Override
		public void renderParticle(final WorldRenderer renderer, final Entity viewer, final float partialTicks, final float rotationX,
				final float rotationZ, final float rotationYZ, final float rotationXY, final float rotationXZ) {
		}

		@Override
		public int getFXLayer() {
			return NO_LAYER;
		}
	}

	private static final class Spark extends EntityFX {
		private Spark(final World world, final double x, final double y, final double z, final double motionX, final double motionY,
				final double motionZ) {
			super(world, x, y, z);
			this.motionX = motionX;
			this.motionY = motionY;
			this.motionZ = motionZ;
			this.particleScale *= SIZE;
			this.particleMaxAge = SHORTEST_LIFE + this.rand.nextInt(LONGER_LIFE);
			if (this.rand.nextInt(4) == 0) {
				this.setRBGColorF(0.6F + this.rand.nextFloat() * 0.2F, 0.6F + this.rand.nextFloat() * 0.3F, this.rand.nextFloat() * 0.2F);
			} else {
				this.setRBGColorF(0.1F + this.rand.nextFloat() * 0.2F, 0.4F + this.rand.nextFloat() * 0.3F, this.rand.nextFloat() * 0.2F);
			}
			this.chooseIcon();
		}

		private void chooseIcon() {
			this.setParticleTextureIndex(FIRST_ICON + ICONS - 1 - this.particleAge * ICONS / (this.particleMaxAge + 1));
		}

		@Override
		public void onUpdate() {
			this.prevPosX = this.posX;
			this.prevPosY = this.posY;
			this.prevPosZ = this.posZ;
			if (++this.particleAge >= this.particleMaxAge) {
				this.setDead();
			}
			this.chooseIcon();
			int half = this.particleMaxAge / 2;
			if (this.particleAge > half) {
				this.setAlphaF(1.0F - (float) (this.particleAge - half) / this.particleMaxAge);
			}
			this.motionY -= FALLING;
			this.moveEntity(this.motionX, this.motionY, this.motionZ);
			this.motionX *= DRAG;
			this.motionY *= DRAG;
			this.motionZ *= DRAG;
			if (this.onGround) {
				this.motionX *= GROUND_DRAG;
				this.motionZ *= GROUND_DRAG;
			}
		}

		@Override
		public int getBrightnessForRender(final float partialTicks) {
			return FULL_LIGHT;
		}

		@Override
		public float getBrightness(final float partialTicks) {
			return 1.0F;
		}
	}
}
