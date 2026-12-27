package com.urntt.versionextra.mixin.spear;

import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.spear.ItemSpear;
import com.urntt.versionextra.spear.SpearKind;
import com.urntt.versionextra.spear.Stabbing;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An arm with a spear takes as long for a swing as the spear for a stab. */
@Mixin(EntityLivingBase.class)
public abstract class StabSwingMixin implements Stabbing {
	/** How long all other swings take without effects. */
	@Unique
	private static final int VERSIONEXTRA$SWING_TICKS = 6;
	/** What the arm holds that swings, or swung last. */
	@Unique
	private SpearKind versionextra$swungSpear;

	@Override
	public boolean versionextra$stabs() {
		return this.versionextra$swungSpear != null;
	}

	/** Once the swing has started, and urntt/version-forge knows with which hand. */
	@Inject(method = "swingItem", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER,
			target = "Lnet/minecraft/entity/EntityLivingBase;isSwingInProgress:Z"))
	private void versionextra$startSwing(final CallbackInfo info) {
		if ((Object) this instanceof EntityPlayer) {
			ItemStack swung = Hands.get().swung((EntityPlayer) (Object) this);
			this.versionextra$swungSpear = ItemSpear.isSpear(swung) ? ItemSpear.kind(swung) : null;
		}
	}

	@Inject(method = "getArmSwingAnimationEnd", at = @At("RETURN"), cancellable = true)
	private void versionextra$takeLonger(final CallbackInfoReturnable<Integer> info) {
		if (this.versionextra$swungSpear != null) {
			info.setReturnValue(info.getReturnValue() - VERSIONEXTRA$SWING_TICKS + this.versionextra$swungSpear.swingTicks());
		}
	}
}
