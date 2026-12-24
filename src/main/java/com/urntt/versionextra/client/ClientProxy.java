package com.urntt.versionextra.client;

import com.urntt.versionextra.CommonProxy;
import com.urntt.versionextra.client.assets.NewerAssetEvents;
import com.urntt.versionextra.client.glide.WingsLayer;
import com.urntt.versionextra.client.gui.GrindstoneScreen;
import com.urntt.versionextra.client.gui.SmithingScreen;
import com.urntt.versionextra.client.item.BrokenItems;
import com.urntt.versionextra.client.item.CooldownOverlay;
import com.urntt.versionextra.client.item.ItemModels;
import com.urntt.versionextra.client.netherite.HorseArmorPack;
import com.urntt.versionextra.client.shield.ShieldModels;
import com.urntt.versionextra.client.totem.TotemAnimation;
import com.urntt.versionextra.client.trim.TrimmedIcons;
import com.urntt.versionextra.client.trim.WornTrims;
import com.urntt.versionextra.cooldown.Cooldowns;
import com.urntt.versionextra.grindstone.ContainerGrindstone;
import com.urntt.versionextra.smithing.ContainerSmithing;
import com.urntt.versionextra.mixin.client.assets.MinecraftAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

/** The mod's client side: what its content looks and sounds like. */
public final class ClientProxy extends CommonProxy {
	private static NewerAssetEvents newerAssets;

	@Override
	public void preInit() {
		Minecraft client = Minecraft.getMinecraft();
		newerAssets = NewerAssetEvents.create(client);
		MinecraftForge.EVENT_BUS.register(newerAssets);
		MinecraftForge.EVENT_BUS.register(new ShieldModels());
		MinecraftForge.EVENT_BUS.register(new CooldownOverlay());
		MinecraftForge.EVENT_BUS.register(new TotemAnimation());
		MinecraftForge.EVENT_BUS.register(new TrimmedIcons());
		((MinecraftAccessor) client).versionextra$defaultResourcePacks().add(new HorseArmorPack(client));
		ItemModels.register();
	}

	@Override
	public void init() {
		((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager()).registerReloadListener(WornTrims.get());
		WingsLayer.add(Minecraft.getMinecraft().getRenderManager());
	}

	public static NewerAssetEvents newerAssets() {
		return newerAssets;
	}

	@Override
	public Object createScreen(final Container window) {
		InventoryPlayer inventory = Minecraft.getMinecraft().thePlayer.inventory;
		return window instanceof ContainerGrindstone ? new GrindstoneScreen((ContainerGrindstone) window, inventory)
				: new SmithingScreen((ContainerSmithing) window, inventory);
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
}
