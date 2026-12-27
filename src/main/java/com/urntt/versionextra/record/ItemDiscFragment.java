package com.urntt.versionextra.record;

import java.util.List;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A ninth of the disc 5 ({@code DiscFragmentItem}). */
public final class ItemDiscFragment extends Item {
	public ItemDiscFragment() {
		this.setCreativeTab(CreativeTabs.tabMaterials);
	}

	@Override
	public EnumRarity getRarity(final ItemStack stack) {
		return EnumRarity.UNCOMMON;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void addInformation(final ItemStack stack, final EntityPlayer player, final List<String> tooltip, final boolean isAdvanced) {
		tooltip.add(StatCollector.translateToLocal("item.version-extra.disc_fragment_5.desc"));
	}
}
