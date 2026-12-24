package com.urntt.versionextra.client.gui;

import com.urntt.versionextra.smithing.ContainerSmithing;
import com.urntt.versionextra.smithing.ItemSmithingTemplate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** The screen of a smithing table ({@code SmithingScreen}). */
public final class SmithingScreen extends TableScreen {
	private static final int TITLE_X = 44;
	private static final int TITLE_Y = 15;
	private static final int ERROR_X = 65;
	private static final int ERROR_Y = 46;
	private static final int ERROR_TEXT_WIDTH = 115;
	private static final int HINT_WIDTH = 170;
	private static final int ICON_SIZE = 16;
	private static final int STAND_X = 141;
	private static final int STAND_Y = 50;
	private static final List<ResourceLocation> TEMPLATES = icons("smithing_template_armor_trim", "smithing_template_netherite_upgrade");
	private static final List<ResourceLocation> TRIMMED = icons("helmet", "chestplate", "leggings", "boots");
	private static final List<ResourceLocation> TRIM_MATERIALS = icons("ingot", "redstone_dust", "lapis_lazuli", "quartz", "diamond", "emerald",
			"amethyst_shard");
	private static final List<ResourceLocation> UPGRADED = icons("helmet", "sword", "chestplate", "pickaxe", "leggings", "axe", "boots", "hoe",
			"shovel");
	private static final List<ResourceLocation> UPGRADE_MATERIALS = icons("ingot");

	private final ContainerSmithing window;
	private final SlotIcons templateIcons = new SlotIcons();
	private final SlotIcons baseIcons = new SlotIcons();
	private final SlotIcons additionIcons = new SlotIcons();
	private final ResultStand stand = new ResultStand();

	public SmithingScreen(final ContainerSmithing window, final InventoryPlayer inventory) {
		super(window, inventory, "smithing");
		this.window = window;
	}

	private static List<ResourceLocation> icons(final String... names) {
		return Arrays.stream(names).map(name -> texture("sprites/container/slot/" + name)).collect(Collectors.toList());
	}

	/** The template in the table, or {@code null}. */
	private ItemSmithingTemplate template() {
		ItemStack stack = this.window.input(ContainerSmithing.TEMPLATE);
		return stack == null ? null : (ItemSmithingTemplate) stack.getItem();
	}

	@Override
	protected boolean isUseless() {
		return this.window.isUseless();
	}

	@Override
	protected int errorX() {
		return ERROR_X;
	}

	@Override
	protected int errorY() {
		return ERROR_Y;
	}

	@Override
	public void updateScreen() {
		super.updateScreen();
		ItemSmithingTemplate template = this.template();
		boolean isTrim = template != null && template.pattern() != null;
		this.templateIcons.tick(TEMPLATES);
		this.baseIcons.tick(template == null ? Collections.emptyList() : isTrim ? TRIMMED : UPGRADED);
		this.additionIcons.tick(template == null ? Collections.emptyList() : isTrim ? TRIM_MATERIALS : UPGRADE_MATERIALS);
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(final float partialTicks, final int mouseX, final int mouseY) {
		super.drawGuiContainerBackgroundLayer(partialTicks, mouseX, mouseY);
		this.drawIcons(this.templateIcons, ContainerSmithing.TEMPLATE, partialTicks);
		this.drawIcons(this.baseIcons, ContainerSmithing.BASE, partialTicks);
		this.drawIcons(this.additionIcons, ContainerSmithing.ADDITION, partialTicks);
		this.stand.draw(this.mc.theWorld, this.window.resultSlot().getStack(), this.guiLeft + STAND_X, this.guiTop + STAND_Y);
	}

	private void drawIcons(final SlotIcons icons, final int index, final float partialTicks) {
		Slot slot = this.window.getSlot(index);
		if (!slot.getHasStack()) {
			icons.draw((picture, alpha) -> this.drawPicture(picture, this.guiLeft + slot.xDisplayPosition, this.guiTop + slot.yDisplayPosition,
					ICON_SIZE, ICON_SIZE, alpha), partialTicks);
		}
	}

	@Override
	protected void drawGuiContainerForegroundLayer(final int mouseX, final int mouseY) {
		this.drawTitles("container.version-extra.upgrade", TITLE_X, TITLE_Y);
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
		super.drawScreen(mouseX, mouseY, partialTicks);
		if (this.isUseless() && this.isPointInRegion(ERROR_X, ERROR_Y, ERROR_WIDTH, ERROR_HEIGHT, mouseX, mouseY)) {
			this.drawHint("container.version-extra.upgrade.error_tooltip", ERROR_TEXT_WIDTH, mouseX, mouseY);
		}
		Slot slot = this.getSlotUnderMouse();
		if (slot != null && !slot.getHasStack() && this.mc.thePlayer.inventory.getItemStack() == null) {
			String hint = this.hint(slot.slotNumber);
			if (hint != null) {
				this.drawHint(hint, HINT_WIDTH, mouseX, mouseY);
			}
		}
	}

	/** The key of what the empty slot {@code index} is for, or {@code null}. */
	private String hint(final int index) {
		ItemSmithingTemplate template = this.template();
		if (index == ContainerSmithing.TEMPLATE) {
			return "container.version-extra.upgrade.missing_template_tooltip";
		}
		if (template == null) {
			return null;
		}
		boolean isUpgrade = template.pattern() == null;
		if (index == ContainerSmithing.BASE) {
			return isUpgrade ? "item.version-extra.smithing_template.netherite_upgrade.base_slot_description"
					: "item.version-extra.smithing_template.armor_trim.base_slot_description";
		}
		if (index == ContainerSmithing.ADDITION) {
			return isUpgrade ? "item.version-extra.smithing_template.netherite_upgrade.additions_slot_description"
					: "item.version-extra.smithing_template.armor_trim.additions_slot_description";
		}
		return null;
	}

	private void drawHint(final String key, final int width, final int mouseX, final int mouseY) {
		this.drawHoveringText(this.fontRendererObj.listFormattedStringToWidth(I18n.format(key), width), mouseX, mouseY);
	}
}
