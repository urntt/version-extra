package com.urntt.versionextra.amethyst;

import com.urntt.versionextra.sound.ExtraSounds;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** The chimes of amethyst that something hits. Those of steps are in {@code mixin.amethyst.StepChimeMixin}. */
final class Chimes {
	private static final float LOWEST_PITCH = 0.5F;
	private static final float PITCHES = 1.2F;

	private Chimes() {
	}

	static void hit(final World world, final BlockPos pos) {
		world.playSoundEffect(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, ExtraSounds.AMETHYST_CHIME, 1.0F,
				LOWEST_PITCH + world.rand.nextFloat() * PITCHES);
	}
}
