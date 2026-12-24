package com.urntt.versionextra.block;

import net.minecraft.block.Block;

/** The sounds of a block that has its own, under the names that 26.4.1 gives them. */
public final class ExtraBlockSounds extends Block.SoundType {
	public ExtraBlockSounds(final String name) {
		super(name, 1.0F, 1.0F);
	}

	@Override
	public String getBreakSound() {
		return this.soundName + ".break";
	}

	@Override
	public String getStepSound() {
		return this.soundName + ".step";
	}
}
