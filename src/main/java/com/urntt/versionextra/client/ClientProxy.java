package com.urntt.versionextra.client;

import com.urntt.versionextra.CommonProxy;
import com.urntt.versionextra.arrow.EntitySpectralArrow;
import com.urntt.versionextra.campfire.TileEntityCampfire;
import com.urntt.versionextra.client.arrow.SpectralArrowRenderer;
import com.urntt.versionextra.client.assets.NewerAssetEvents;
import com.urntt.versionextra.client.bundle.BundleTooltip;
import com.urntt.versionextra.client.bundle.BundleWheel;
import com.urntt.versionextra.client.campfire.CampfireFood;
import com.urntt.versionextra.client.campfire.CampfireSmoke;
import com.urntt.versionextra.client.compat.viaforge.NewerHeights;
import com.urntt.versionextra.client.crossbow.CrossbowModels;
import com.urntt.versionextra.client.crossbow.CrossbowRocketRenderer;
import com.urntt.versionextra.client.glide.WingsLayer;
import com.urntt.versionextra.client.gui.FurnaceScreens;
import com.urntt.versionextra.client.gui.GrindstoneScreen;
import com.urntt.versionextra.client.gui.ShulkerBoxScreen;
import com.urntt.versionextra.client.gui.SmithingScreen;
import com.urntt.versionextra.client.gui.StonecutterScreen;
import com.urntt.versionextra.client.height.ServerHeights;
import com.urntt.versionextra.client.horse.HorseArmorPack;
import com.urntt.versionextra.client.item.BrokenItems;
import com.urntt.versionextra.client.item.FrameTime;
import com.urntt.versionextra.client.item.HeldShapes;
import com.urntt.versionextra.client.item.ItemModels;
import com.urntt.versionextra.client.mace.SmashDust;
import com.urntt.versionextra.client.shield.ShieldModels;
import com.urntt.versionextra.client.shulker.ShulkerBoxRenderer;
import com.urntt.versionextra.client.spear.SpearJolts;
import com.urntt.versionextra.client.spyglass.Scope;
import com.urntt.versionextra.client.spyglass.SpyglassLayer;
import com.urntt.versionextra.client.totem.TotemAnimation;
import com.urntt.versionextra.client.translated.RealContent;
import com.urntt.versionextra.client.trident.SpinLayer;
import com.urntt.versionextra.client.trident.TridentRenderer;
import com.urntt.versionextra.client.trim.TrimmedIcons;
import com.urntt.versionextra.client.trim.WornTrims;
import com.urntt.versionextra.client.wind.Gust;
import com.urntt.versionextra.client.wind.WindChargeRenderer;
import com.urntt.versionextra.compat.VersionForge;
import com.urntt.versionextra.cooldown.Cooldowns;
import com.urntt.versionextra.crossbow.EntityCrossbowRocket;
import com.urntt.versionextra.grindstone.ContainerGrindstone;
import com.urntt.versionextra.height.HeightRange;
import com.urntt.versionextra.mixin.client.assets.MinecraftAccessor;
import com.urntt.versionextra.shulker.TileEntityShulkerBox;
import com.urntt.versionextra.smithing.ContainerSmithing;
import com.urntt.versionextra.stonecutter.ContainerStonecutter;
import com.urntt.versionextra.trident.EntityTrident;
import com.urntt.versionextra.wind.EntityWindCharge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Loader;

/** The mod's client side: what its content looks and sounds like. */
public final class ClientProxy extends CommonProxy {
	private static final String VIAFORGE = "viaforge";

	private static NewerAssetEvents newerAssets;

	@Override
	public void preInit() {
		Minecraft client = Minecraft.getMinecraft();
		newerAssets = NewerAssetEvents.create(client);
		MinecraftForge.EVENT_BUS.register(newerAssets);
		MinecraftForge.EVENT_BUS.register(new ShieldModels());
		MinecraftForge.EVENT_BUS.register(new FrameTime());
		MinecraftForge.EVENT_BUS.register(new TotemAnimation());
		MinecraftForge.EVENT_BUS.register(new TrimmedIcons());
		MinecraftForge.EVENT_BUS.register(new ServerHeights());
		MinecraftForge.EVENT_BUS.register(new FurnaceScreens());
		MinecraftForge.EVENT_BUS.register(new CampfireSmoke.Pictures());
		MinecraftForge.EVENT_BUS.register(new Gust.Pictures());
		MinecraftForge.EVENT_BUS.register(new ShulkerBoxScreen.Opener());
		MinecraftForge.EVENT_BUS.register(new BundleTooltip());
		MinecraftForge.EVENT_BUS.register(new BundleWheel());
		MinecraftForge.EVENT_BUS.register(new HeldShapes());
		MinecraftForge.EVENT_BUS.register(new CrossbowModels());
		MinecraftForge.EVENT_BUS.register(new Scope());
		RealContent.register();
		RenderingRegistry.registerEntityRenderingHandler(EntitySpectralArrow.class, SpectralArrowRenderer::new);
		RenderingRegistry.registerEntityRenderingHandler(EntityWindCharge.class, WindChargeRenderer::new);
		RenderingRegistry.registerEntityRenderingHandler(EntityCrossbowRocket.class, CrossbowRocketRenderer::new);
		RenderingRegistry.registerEntityRenderingHandler(EntityTrident.class, TridentRenderer::new);
		ClientRegistry.bindTileEntitySpecialRenderer(TileEntityCampfire.class, new CampfireFood());
		ClientRegistry.bindTileEntitySpecialRenderer(TileEntityShulkerBox.class, new ShulkerBoxRenderer());
		((MinecraftAccessor) client).versionextra$defaultResourcePacks().add(new HorseArmorPack(client));
		ItemModels.register();
	}

	/** In a world that a server sends, the same as there. */
	@Override
	public HeightRange heights(final World world) {
		return world.isRemote ? ServerHeights.of(isOverworld(world)) : super.heights(world);
	}

	@Override
	public void init() {
		((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager()).registerReloadListener(WornTrims.get());
		WingsLayer.add(Minecraft.getMinecraft().getRenderManager());
		SpyglassLayer.add(Minecraft.getMinecraft().getRenderManager());
		SpinLayer.add(Minecraft.getMinecraft().getRenderManager());
		VersionForge.addEffectPictures();
	}

	@Override
	public void postInit() {
		// ViaForge starts together with the other mods' init.
		if (Loader.isModLoaded(VIAFORGE)) {
			NewerHeights.register();
		}
	}

	public static NewerAssetEvents newerAssets() {
		return newerAssets;
	}

	@Override
	public Object createScreen(final Container window) {
		InventoryPlayer inventory = Minecraft.getMinecraft().thePlayer.inventory;
		if (window instanceof ContainerGrindstone) {
			return new GrindstoneScreen((ContainerGrindstone) window, inventory);
		}
		if (window instanceof ContainerStonecutter) {
			return new StonecutterScreen((ContainerStonecutter) window, inventory);
		}
		return new SmithingScreen((ContainerSmithing) window, inventory);
	}

	@Override
	public void showCampfireSmoke(final World world, final BlockPos pos, final boolean isSignal, final boolean isGoingOut) {
		CampfireSmoke.show(world, pos, isSignal, isGoingOut);
	}

	@Override
	public void startCooldown(final Item item, final int ticks) {
		Minecraft client = Minecraft.getMinecraft();
		client.addScheduledTask(() -> {
			EntityPlayerSP player = client.thePlayer;
			if (player == null) {
				return;
			}
			Cooldowns.start(player, item, ticks);
			// 1.8.9's server does not tell when it ended the use.
			if (player.isUsingItem() && player.getItemInUse().getItem() == item) {
				player.stopUsingItem();
			}
		});
	}

	@Override
	public void showBrokenItem(final int entityId, final ItemStack stack) {
		Minecraft client = Minecraft.getMinecraft();
		client.addScheduledTask(() -> {
			if (client.theWorld != null) {
				BrokenItems.show(client.theWorld.getEntityByID(entityId), stack);
			}
		});
	}

	@Override
	public void showTotem(final int entityId) {
		Minecraft client = Minecraft.getMinecraft();
		client.addScheduledTask(() -> {
			if (client.theWorld != null) {
				TotemAnimation.start(client.theWorld.getEntityByID(entityId));
			}
		});
	}

	@Override
	public void showGusts(final Vec3 center, final boolean areMany) {
		Minecraft client = Minecraft.getMinecraft();
		client.addScheduledTask(() -> {
			if (client.theWorld != null) {
				Gust.start(client.theWorld, center, areMany);
			}
		});
	}

	@Override
	public void showSmash(final BlockPos ground) {
		Minecraft client = Minecraft.getMinecraft();
		client.addScheduledTask(() -> {
			if (client.theWorld != null) {
				SmashDust.start(client.theWorld, ground);
			}
		});
	}

	@Override
	public void showSpearHit(final int entityId) {
		Minecraft client = Minecraft.getMinecraft();
		client.addScheduledTask(() -> {
			if (client.theWorld != null) {
				SpearJolts.start(client.theWorld.getEntityByID(entityId));
			}
		});
	}

	@Override
	public void pushPlayer(final Vec3 push) {
		Minecraft client = Minecraft.getMinecraft();
		client.addScheduledTask(() -> {
			if (client.thePlayer != null) {
				client.thePlayer.addVelocity(push.xCoord, push.yCoord, push.zCoord);
			}
		});
	}
}
