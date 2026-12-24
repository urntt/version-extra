package com.urntt.versionextra.smithing;

import com.urntt.versionextra.trim.TrimPattern;
import java.util.List;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A smithing template: one for each pattern of armor trims, and the one that makes netherite equipment. */
public final class ItemSmithingTemplate extends Item {
	private final TrimPattern pattern;
	private final EnumRarity rarity;

	/** The {@code pattern} is {@code null} for the netherite upgrade. */
	public ItemSmithingTemplate(final TrimPattern pattern) {
		this.pattern = pattern;
		this.rarity = rarity(pattern);
		this.setCreativeTab(CreativeTabs.tabMaterials);
	}

	/** How hard they are to find in the newer game. */
	private static EnumRarity rarity(final TrimPattern pattern) {
		if (pattern == null) {
			return EnumRarity.UNCOMMON;
		}
		switch (pattern) {
			case WARD:
			case EYE:
			case VEX:
			case SPIRE:
				return EnumRarity.RARE;
			case SILENCE:
				return EnumRarity.EPIC;
			default:
				return EnumRarity.UNCOMMON;
		}
	}

	/** The pattern that it gives to armor, or {@code null} for the netherite upgrade. */
	public TrimPattern pattern() {
		return this.pattern;
	}

	@Override
	public EnumRarity getRarity(final ItemStack stack) {
		return this.rarity;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void addInformation(final ItemStack stack, final EntityPlayer player, final List<String> lines, final boolean isAdvanced) {
		lines.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("item.version-extra.smithing_template"));
		lines.add("");
		lines.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("item.version-extra.smithing_template.applies_to"));
		lines.add(" " + EnumChatFormatting.BLUE + StatCollector.translateToLocal(this.pattern == null
				? "item.version-extra.smithing_template.netherite_upgrade.applies_to"
				: "item.version-extra.smithing_template.armor_trim.applies_to"));
		lines.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("item.version-extra.smithing_template.ingredients"));
		lines.add(" " + EnumChatFormatting.BLUE + StatCollector.translateToLocal(this.pattern == null
				? "item.version-extra.smithing_template.netherite_upgrade.ingredients"
				: "item.version-extra.smithing_template.armor_trim.ingredients"));
	}
}
