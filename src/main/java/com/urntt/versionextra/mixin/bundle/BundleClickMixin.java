package com.urntt.versionextra.mixin.bundle;

import com.urntt.versionextra.bundle.BundleClicks;
import com.urntt.versionextra.bundle.ItemBundle;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets clicks with a bundle and on one do something else ({@code tryItemClickBehaviourOverride}). */
@Mixin(Container.class)
public abstract class BundleClickMixin {
	/** The ways to click that 1.8.9 only has numbers for. */
	@Unique
	private static final int versionextra$CLICK = 0;
	@Unique
	private static final int versionextra$DRAG = 5;
	@Unique
	private static final int versionextra$DRAGGING = 1;
	@Unique
	private static final int versionextra$END_OF_DRAG = 2;

	@Shadow
	public List<Slot> inventorySlots;
	@Shadow
	private int dragMode;
	@Shadow
	private int dragEvent;
	@Shadow
	@Final
	private Set<Slot> dragSlots;

	@Shadow
	protected abstract void resetDrag();

	@Shadow
	public abstract ItemStack slotClick(int slotId, int clickedButton, int mode, EntityPlayer player);

	@Inject(method = "slotClick", at = @At("HEAD"), cancellable = true)
	private void versionextra$clickBundle(final int slotId, final int clickedButton, final int mode, final EntityPlayer player,
			final CallbackInfoReturnable<ItemStack> info) {
		if (mode == versionextra$DRAG) {
			this.versionextra$dropBundle(clickedButton, player, info);
		} else if (mode == versionextra$CLICK && this.dragEvent == 0 && clickedButton >= 0 && clickedButton <= 1 && slotId >= 0) {
			ItemStack bundle = BundleClicks.click(player, this.inventorySlots.get(slotId), clickedButton == 1);
			if (bundle != null) {
				// The server compares this with what the client got, and sends it the whole window if they differ.
				info.setReturnValue(bundle.copy());
			}
		}
	}

	/** To the newer game, dragging over one slot alone is a click on it. */
	@Unique
	private void versionextra$dropBundle(final int clickedButton, final EntityPlayer player, final CallbackInfoReturnable<ItemStack> info) {
		if (Container.getDragEvent(clickedButton) == versionextra$END_OF_DRAG && this.dragEvent == versionextra$DRAGGING
				&& this.dragSlots.size() == 1 && ItemBundle.isBundle(player.inventory.getItemStack())) {
			int slot = this.dragSlots.iterator().next().slotNumber;
			int button = this.dragMode;
			this.resetDrag();
			info.setReturnValue(this.slotClick(slot, button, versionextra$CLICK, player));
		}
	}
}
