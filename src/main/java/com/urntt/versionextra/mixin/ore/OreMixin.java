package com.urntt.versionextra.mixin.ore;

import com.urntt.versionextra.ore.RawOres;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockOre;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes iron and gold ore drop raw iron and raw gold. Vanilla multiplies with Fortune whatever is not the ore itself. */
@Mixin(BlockOre.class)
public abstract class OreMixin {
	@Inject(method = "getItemDropped", at = @At("HEAD"), cancellable = true)
	private void versionextra$dropRaw(final IBlockState state, final Random random, final int fortune, final CallbackInfoReturnable<Item> cir) {
		Item raw = RawOres.of((Block) (Object) this);
		if (raw != null) {
			cir.setReturnValue(raw);
		}
	}
}
