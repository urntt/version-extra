package com.urntt.versionextra.block;

import net.minecraft.block.Block;

/** The sounds of a block that has its own, under the names that 26.4.1 gives them. */
public final class ExtraBlockSounds extends Block.SoundType {
	private final String place;
	private final String step;

	private ExtraBlockSounds(final String name, final String place, final String step) {
		super(name, 1.0F, 1.0F);
		this.place = place;
		this.step = step;
	}

	/** The sounds of a block that sounds the same when it is placed and when it breaks, as all of 1.8.9's do. */
	public static ExtraBlockSounds of(final String name) {
		return new ExtraBlockSounds(name, name + ".break", name + ".step");
	}

	public static ExtraBlockSounds withPlacing(final String name) {
		return new ExtraBlockSounds(name, name + ".place", name + ".step");
	}

	/** These sounds, but with the steps of another block. */
	public ExtraBlockSounds steppedOnLike(final ExtraBlockSounds other) {
		return new ExtraBlockSounds(this.soundName, this.place, other.step);
	}

	@Override
	public String getBreakSound() {
		return this.soundName + ".break";
	}

	@Override
	public String getStepSound() {
		return this.step;
	}

	@Override
	public String getPlaceSound() {
		return this.place;
	}
}
