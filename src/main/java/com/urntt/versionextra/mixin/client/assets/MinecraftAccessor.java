package com.urntt.versionextra.mixin.client.assets;

import java.io.File;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourcePack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What {@code com.urntt.versionextra.client.assets} needs to add the newer release's sounds and textures to the game. */
@Mixin(Minecraft.class)
public interface MinecraftAccessor {
	/** The game's own resources and those of the mods, in the order in which later ones go over earlier ones. */
	@Accessor("defaultResourcePacks")
	List<IResourcePack> versionextra$defaultResourcePacks();

	/** The folder in which the launcher keeps every version's sounds. */
	@Accessor("fileAssets")
	File versionextra$launcherAssets();
}
