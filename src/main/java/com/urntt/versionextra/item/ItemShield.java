package com.urntt.versionextra.item;

import com.urntt.versionextra.cooldown.Cooldowns;
import com.urntt.versionextra.shield.ShieldDecoration;
import java.util.List;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.oredict.OreDictionary;

/** The shield, which {@link com.urntt.versionextra.shield.ShieldBlocking} lets block. */
public final class ItemShield extends Item {
	private static final int DURABILITY = 336;
	private static final int LONGEST_USE = 72000;

	ItemShield() {
		this.setMaxStackSize(1);
		this.setMaxDamage(DURABILITY);
		this.setCreativeTab(CreativeTabs.tabCombat);
	}

	@Override
	public EnumAction getItemUseAction(final ItemStack stack) {
		return EnumAction.BLOCK;
	}

	@Override
	public int getMaxItemUseDuration(final ItemStack stack) {
		return LONGEST_USE;
	}

	@Override
	public ItemStack onItemRightClick(final ItemStack stack, final World world, final EntityPlayer player) {
		if (!Cooldowns.isActive(player, this)) {
			player.setItemInUse(stack, this.getMaxItemUseDuration(stack));
		}
		return stack;
	}

	@Override
	public boolean getIsRepairable(final ItemStack shield, final ItemStack material) {
		return OreDictionary.getOres(ExtraRecipes.PLANKS).stream().anyMatch(planks -> OreDictionary.itemMatches(planks, material, false));
	}

	@Override
	public String getUnlocalizedName(final ItemStack stack) {
		EnumDyeColor color = ShieldDecoration.color(stack);
		return color == null ? super.getUnlocalizedName(stack) : super.getUnlocalizedName(stack) + "." + color.getUnlocalizedName();
	}

	/** Lists the patterns as banners do, whose data the shield's has the form of. */
	@SideOnly(Side.CLIENT)
	@Override
	public void addInformation(final ItemStack stack, final EntityPlayer player, final List<String> tooltip, final boolean advanced) {
		Items.banner.addInformation(stack, player, tooltip, advanced);
	}
}
