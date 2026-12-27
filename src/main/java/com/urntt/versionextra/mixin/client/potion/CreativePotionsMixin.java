package com.urntt.versionextra.mixin.client.potion;

import com.urntt.versionextra.potion.ExtraPotion;
import java.util.List;
import java.util.Map;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shows the {@link ExtraPotion}s in the creative inventory. */
@Mixin(ItemPotion.class)
public abstract class CreativePotionsMixin {
	@Shadow
	@Final
	private static Map<List<PotionEffect>, Integer> SUB_ITEMS_CACHE;

	/** Once the game has listed its own. */
	@Inject(method = "getSubItems", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
	private void versionextra$list(final Item item, final CreativeTabs tab, final List<ItemStack> items, final CallbackInfo info) {
		for (ExtraPotion potion : ExtraPotion.values()) {
			for (int metadata : potion.all()) {
				SUB_ITEMS_CACHE.putIfAbsent(potion.effects(metadata), metadata);
			}
		}
	}
}
