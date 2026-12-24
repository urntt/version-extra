package com.urntt.versionextra.mixin.glide;

import com.urntt.versionextra.glide.GlideRocket;
import com.urntt.versionextra.glide.Gliding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFirework;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gliding players use firework rockets on themselves ({@code FireworkRocketItem.use}). 1.8.9's have no use in the air. */
@Mixin(Item.class)
public abstract class ItemUseMixin {
	@Inject(method = "onItemRightClick", at = @At("HEAD"))
	private void versionextra$pullGlidingPlayer(final ItemStack stack, final World world, final EntityPlayer player,
			final CallbackInfoReturnable<ItemStack> cir) {
		if (!((Object) this instanceof ItemFirework) || !Gliding.isGliding(player)) {
			return;
		}
		if (!world.isRemote) {
			world.spawnEntityInWorld(new GlideRocket(world, stack, player));
			player.triggerAchievement(StatList.objectUseStats[Item.getIdFromItem((Item) (Object) this)]);
		}
		if (!player.capabilities.isCreativeMode) {
			stack.stackSize--;
		}
	}
}
