package com.urntt.versionextra.client.item;

import com.urntt.versionextra.client.Pose;
import javax.vecmath.Matrix4f;

/**
 * Where the newer game holds and shows items that have a shape of their own. Its places are for frames that differ from 1.8.9's, so
 * what 1.8.9 does before it asks a model for its place is undone here. The models have to say that they are flat, because
 * 1.8.9 only has one frame for those.
 *
 * <p>urntt/version-forge draws a left hand into a mirrored view, in which the newer game's numbers for the left hand hold.
 */
public final class NewerPlaces {
	private static final float PIXEL = 1.0F / 16.0F;
	/** 1.8.9 draws flat models twice as large, and then every model half as large. */
	private static final float FLAT_SCALE = 2.0F;
	public static final float MODEL_SCALE = 0.5F;

	/** What 1.8.9's item in first person has around it, up to where the newer game places its own. */
	private static final Pose OWN_ARM = new Pose().scale(2.5F).rotateY(-45.0F);
	/** From 1.8.9's place at the end of an arm to the newer game's. */
	private static final Pose HAND = new Pose().translate(0.0625F, -0.4375F, -0.0625F).rotateX(-90.0F).rotateY(180.0F)
			.translate(0.0625F, 0.125F, -0.625F);

	private NewerPlaces() {
	}

	/** A place as the files of the newer game give it, with the translation in pixels. */
	public static Matrix4f display(final float rotationX, final float rotationY, final float rotationZ, final float x, final float y,
			final float z, final float scale) {
		return new Pose().translate(x * PIXEL, y * PIXEL, z * PIXEL).rotateX(rotationX).rotateY(rotationY).rotateZ(rotationZ).scale(scale)
				.matrix();
	}

	/** In the hand of the player who looks at it. */
	public static Matrix4f own(final Matrix4f display) {
		return place(OWN_ARM, display);
	}

	/** The same after 1.8.9 has moved the item by {@code pose} because the player uses it. */
	public static Matrix4f ownAfter(final Pose pose, final Matrix4f display) {
		return place(new Pose().undo(pose).multiply(OWN_ARM.matrix()), display);
	}

	/** In a hand seen from outside. */
	public static Matrix4f inHand(final Matrix4f display) {
		return place(HAND, display);
	}

	/** On a head, in the frame that the newer game has there. */
	public static Matrix4f onHead(final Matrix4f display) {
		return place(new Pose(), display);
	}

	/** Goes from 1.8.9's frame to the newer one, and then to {@code display}. */
	public static Matrix4f place(final Pose frame, final Matrix4f display) {
		return new Pose().scale(1.0F / FLAT_SCALE).multiply(frame.matrix()).multiply(display).scale(1.0F / MODEL_SCALE).matrix();
	}
}
