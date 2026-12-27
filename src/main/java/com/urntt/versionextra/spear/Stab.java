package com.urntt.versionextra.spear;

import com.urntt.versionextra.compat.VersionForge;
import com.urntt.versionextra.network.ExtraNetwork;
import com.urntt.versionextra.network.StabMessage;
import com.urntt.versionextra.sound.ExtraSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

/** What a spear does when its holder clicks: it hits everyone in a line, or nobody ({@code PiercingWeapon.attack}). */
public final class Stab {
	/** How many ticks before a spear has recovered the server already lets it stab, because it may count a bit behind the client. */
	private static final int TOLERANCE = 5;

	private Stab() {
	}

	/** Called on the client of {@code player} when they click with {@code spear}. */
	public static void click(final EntityPlayer player, final ItemStack spear) {
		SpearKind kind = ItemSpear.kind(spear);
		if (!Recovery.isOver(player, kind, 0)) {
			return;
		}
		// The server lets others see the arm.
		player.swingItem();
		ExtraNetwork.sendToServer(new StabMessage());
		recover(player);
		player.playSound(kind.stabSound(), 1.0F, 1.0F);
	}

	/** Called on the server when the client of {@code player} says that they stab. */
	public static void attack(final EntityPlayerMP player) {
		ItemStack spear = player.getHeldItem();
		if (player.isSpectator() || !player.isEntityAlive() || !ItemSpear.isSpear(spear) || !Recovery.isOver(player, ItemSpear.kind(spear), TOLERANCE)) {
			return;
		}
		SpearKind kind = ItemSpear.kind(spear);
		float damage = (float) player.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
		float strength = Recovery.strength(player, kind);
		SpearHit hit = SpearHit.ofStab(player, spear, damage, strength);
		boolean hitAny = false;
		for (Entity target : Reach.touched(player)) {
			hitAny |= hit.strike(target);
		}
		recover(player);
		Lunge.start(player, spear);
		if (hitAny) {
			ExtraSounds.play(player, kind.hitSound(), 1.0F, 1.0F);
		}
		player.playSound(kind.stabSound(), 1.0F, 1.0F);
	}

	private static void recover(final EntityPlayer player) {
		Recovery.restart(player);
		VersionForge.recover(player);
	}
}
