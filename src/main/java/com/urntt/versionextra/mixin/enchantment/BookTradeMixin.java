package com.urntt.versionextra.mixin.enchantment;

import com.urntt.versionextra.enchantment.ExtraEnchantment;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.passive.EntityVillager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Librarians sell books with an {@link ExtraEnchantment} as often as those with one of the game's. */
@Mixin(EntityVillager.ListEnchantedBookForEmeralds.class)
public abstract class BookTradeMixin {
	@ModifyVariable(method = "modifyMerchantRecipeList", at = @At("STORE"), ordinal = 0)
	private Enchantment versionextra$offerMore(final Enchantment enchantment) {
		List<ExtraEnchantment> more = ExtraEnchantment.traded();
		int choice = ThreadLocalRandom.current().nextInt(Enchantment.enchantmentsBookList.length + more.size());
		return choice < more.size() ? more.get(choice) : enchantment;
	}
}
