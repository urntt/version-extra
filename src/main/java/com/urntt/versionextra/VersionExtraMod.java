package com.urntt.versionextra;

import net.minecraftforge.fml.common.Mod;

/**
 * The mod's entry point. Name and description come from {@code mcmod.info} and the version from
 * {@code version.properties}, both filled in by the build. The mixins in {@code mixins.version-extra.json} are loaded
 * by Mixin's tweaker, which the jar's manifest names.
 *
 * <p>It declares no {@code acceptableRemoteVersions}: by Forge's default, a server with the mod then only lets clients
 * with the same version of it in, because others could not read its blocks and items, while clients with the mod can
 * join every server.
 */
@Mod(modid = VersionExtraMod.MOD_ID, useMetadata = true, acceptedMinecraftVersions = "[1.8.9]")
public final class VersionExtraMod {
	public static final String MOD_ID = "version-extra";
}
