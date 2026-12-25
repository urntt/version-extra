package com.urntt.versionextra;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.compat.VersionForge;
import com.urntt.versionextra.cooldown.Cooldowns;
import com.urntt.versionextra.glide.GlideRocket;
import com.urntt.versionextra.gui.ExtraGuis;
import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.item.ExtraRecipes;
import com.urntt.versionextra.netherite.Netherite;
import com.urntt.versionextra.network.ExtraNetwork;
import com.urntt.versionextra.smithing.SmithingRecipes;
import net.minecraft.block.BlockDispenser;
import net.minecraft.init.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.registry.EntityRegistry;

/**
 * The mod's entry point. Name and description come from {@code mcmod.info} and the version from
 * {@code version.properties}, both filled in by the build. The mixins in {@code mixins.version-extra.json} are loaded
 * by Mixin's tweaker, which the jar's manifest names.
 *
 * <p>It declares no {@code acceptableRemoteVersions}: by Forge's default, a server with the mod then only lets clients
 * with the same version of it in, because others could not read its blocks and items, while clients with the mod can
 * join every server.
 */
@Mod(
		modid = VersionExtraMod.MOD_ID,
		useMetadata = true,
		acceptedMinecraftVersions = "[1.8.9]",
		dependencies = "after:version",
		guiFactory = "com.urntt.versionextra.client.ExtraGuiFactory")
public final class VersionExtraMod {
	public static final String MOD_ID = "version-extra";
	/** As far and as often as the game tells of its own firework rockets. */
	private static final int ROCKET_RANGE = 64;
	private static final int ROCKET_UPDATE_TICKS = 10;

	@SidedProxy(clientSide = "com.urntt.versionextra.client.ClientProxy", serverSide = "com.urntt.versionextra.CommonProxy")
	public static CommonProxy proxy;

	@Mod.Instance
	public static VersionExtraMod instance;

	@Mod.EventHandler
	public void preInit(final FMLPreInitializationEvent event) {
		Hands.find();
		ExtraBlocks.register();
		ExtraItems.register();
		Netherite.register();
		SmithingRecipes.register();
		VersionForge.register();
		ExtraNetwork.register();
		EntityRegistry.registerModEntity(GlideRocket.class, "glide_rocket", 0, this, ROCKET_RANGE, ROCKET_UPDATE_TICKS, true);
		MinecraftForge.EVENT_BUS.register(new Cooldowns.Clock());
		MinecraftForge.EVENT_BUS.register(new Netherite.Wearers());
		proxy.preInit();
	}

	@Mod.EventHandler
	public void init(final FMLInitializationEvent event) {
		ExtraRecipes.register();
		NetworkRegistry.INSTANCE.registerGuiHandler(this, new ExtraGuis());
		// The game puts all of its armor on the same way, by the slot that it belongs in.
		BlockDispenser.dispenseBehaviorRegistry.putObject(ExtraItems.ELYTRA,
				BlockDispenser.dispenseBehaviorRegistry.getObject(Items.iron_chestplate));
		proxy.init();
	}

	@Mod.EventHandler
	public void postInit(final FMLPostInitializationEvent event) {
		proxy.postInit();
	}
}
