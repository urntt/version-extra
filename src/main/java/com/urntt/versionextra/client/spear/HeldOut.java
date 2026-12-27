package com.urntt.versionextra.client.spear;

import com.urntt.versionextra.spear.SpearKind;
import net.minecraft.util.MathHelper;

/**
 * How far a spear is that someone holds out ({@code SpearAnimations.UseParams}): it is raised before it does anything, sways when it
 * soon does not throw off riders any more, sinks when it does not push any more, and goes back up in the end. All parts go from 0 to 1.
 */
final class HeldOut {
	private static final int SWAYING_TICKS = 20;
	private static final int SINKING_TICKS = 40;
	private static final int SINKING_LATER = 20;
	private static final int ENDING_TICKS = 5;
	private static final float SLOW = 19.0F;
	private static final float FAST = 30.0F;

	final float raised;
	/** The first half of raising it, most of the rest, and the end. */
	final float raisedFirst;
	final float raisedNext;
	final float raisedLast;
	final float swayed;
	final float sunk;
	final float ended;
	/** By how much it sways. */
	final float sway;
	/** Where it is while it sways, slowly and fast. */
	final float slowSway;
	final float fastSway;

	/** One of this {@code kind} after {@code ticks}. */
	HeldOut(final SpearKind kind, final float ticks) {
		int delay = kind.delay();
		int swayEnd = delay + kind.unseating();
		int sinkEnd = delay + kind.pushing();
		int end = delay + kind.hurting();
		this.raised = Easing.progress(ticks, 0.0F, delay);
		this.raisedFirst = Easing.progress(this.raised, 0.0F, 0.5F);
		this.raisedNext = Easing.progress(this.raised, 0.5F, 0.8F);
		this.raisedLast = Easing.progress(this.raised, 0.8F, 1.0F);
		this.swayed = Easing.progress(ticks, swayEnd - SWAYING_TICKS, swayEnd);
		this.sunk = Easing.outCubic(Easing.inOutElastic(Easing.progress(ticks - SINKING_LATER, sinkEnd - SINKING_TICKS, sinkEnd)));
		this.ended = Easing.progress(ticks, end - ENDING_TICKS, end);
		this.sway = 2.0F * Easing.outCirc(this.swayed) - 2.0F * Easing.inCirc(this.ended);
		this.slowSway = MathHelper.sin((float) Math.toRadians(ticks * SLOW)) * this.sway;
		this.fastSway = MathHelper.sin((float) Math.toRadians(ticks * FAST)) * this.sway;
	}
}
