package com.urntt.versionextra.client;

import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.client.IModGuiFactory;

/** Lets the "Config" button in Forge's list of mods open the screen about the newer sounds and textures. */
public final class ExtraGuiFactory implements IModGuiFactory {
	@Override
	public void initialize(final Minecraft minecraftInstance) {
	}

	@Override
	public Class<? extends GuiScreen> mainConfigGuiClass() {
		return ConfigScreen.class;
	}

	@Override
	public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() {
		return null;
	}

	@Override
	public RuntimeOptionGuiHandler getHandlerFor(final RuntimeOptionCategoryElement element) {
		return null;
	}

	/** Forge creates the screen by its class. The mod has no other settings, so this one gives way to the one about the files. */
	public static final class ConfigScreen extends GuiScreen {
		private final GuiScreen parent;

		public ConfigScreen(final GuiScreen parent) {
			this.parent = parent;
		}

		@Override
		public void initGui() {
			this.mc.displayGuiScreen(ClientProxy.newerAssets().screen(this.parent));
		}
	}
}
