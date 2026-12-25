package com.urntt.versionextra.core;

import java.util.List;
import java.util.Set;
import org.spongepowered.asm.lib.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Leaves out the mixins for code that is not there, because OptiFine replaces parts of the game's with its own. Names of
 * packages tell which mixins those are.
 */
public final class MixinPlugin implements IMixinConfigPlugin {
	/** Without OptiFine, and with its versions up to HD U I7. */
	private static final String VANILLA_ONLY = ".vanilla.";
	/** With OptiFine's versions from HD U L5 on, which find out in a way of their own what there is to draw. */
	private static final String OPTIFINE_ONLY = ".optifine.";
	private static final String OPTIFINE_CLASS = "net/optifine/render/ChunkVisibility.class";

	private final boolean isOptiFine = MixinPlugin.class.getClassLoader().getResource(OPTIFINE_CLASS) != null;

	@Override
	public boolean shouldApplyMixin(final String target, final String mixin) {
		return !mixin.contains(this.isOptiFine ? VANILLA_ONLY : OPTIFINE_ONLY);
	}

	@Override
	public void onLoad(final String mixinPackage) {
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public void acceptTargets(final Set<String> ownTargets, final Set<String> otherTargets) {
	}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(final String target, final ClassNode node, final String mixin, final IMixinInfo info) {
	}

	@Override
	public void postApply(final String target, final ClassNode node, final String mixin, final IMixinInfo info) {
	}
}
