package com.urntt.versionextra.gui;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.grindstone.ContainerGrindstone;
import com.urntt.versionextra.smithing.ContainerSmithing;
import com.urntt.versionextra.stonecutter.ContainerStonecutter;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

/** The windows of the mod's blocks, by the numbers with which the server tells the client to open them. */
public final class ExtraGuis implements IGuiHandler {
	public static final int GRINDSTONE = 0;
	public static final int SMITHING_TABLE = 1;
	public static final int STONECUTTER = 2;

	public static void open(final EntityPlayer player, final int id, final BlockPos pos) {
		player.openGui(VersionExtraMod.instance, id, player.worldObj, pos.getX(), pos.getY(), pos.getZ());
	}

	@Override
	public Container getServerGuiElement(final int id, final EntityPlayer player, final World world, final int x, final int y, final int z) {
		BlockPos pos = new BlockPos(x, y, z);
		switch (id) {
			case GRINDSTONE:
				return new ContainerGrindstone(player.inventory, pos);
			case SMITHING_TABLE:
				return new ContainerSmithing(player.inventory, pos);
			case STONECUTTER:
				return new ContainerStonecutter(player.inventory, pos);
			default:
				return null;
		}
	}

	@Override
	public Object getClientGuiElement(final int id, final EntityPlayer player, final World world, final int x, final int y, final int z) {
		return VersionExtraMod.proxy.createScreen(this.getServerGuiElement(id, player, world, x, y, z));
	}
}
