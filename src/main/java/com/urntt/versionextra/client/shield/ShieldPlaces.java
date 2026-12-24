package com.urntt.versionextra.client.shield;

import com.urntt.versionextra.client.Pose;
import java.util.function.Function;
import javax.vecmath.Matrix4f;
import javax.vecmath.Vector3f;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;

/**
 * Where the newer game holds and shows a shield. Its places are for frames that differ from 1.8.9's, so what 1.8.9 does before
 * it asks a model for its place is undone here.
 */
final class ShieldPlaces {
	private static final float PIXEL = 1.0F / 16.0F;
	/** 1.8.9 draws flat models twice as large, and then every model half as large. */
	private static final float FLAT_SCALE = 2.0F;
	private static final float MODEL_SCALE = 0.5F;
	/** How far above the ground 1.8.9 draws dropped items, and how far above it the newer game keeps their lowest points. */
	private static final float DROPPED_HEIGHT = 0.25F;
	private static final float DROPPED_GAP = 0.0625F;

	/** What 1.8.9's item in first person has around it, up to where the newer game places its own. */
	private static final Pose OWN_ARM = new Pose().scale(2.5F).rotateY(-45.0F);
	private static final Pose BLOCKING_ARM = new Pose().translate(-0.5F, 0.2F, 0.0F).rotateY(30.0F).rotateX(-80.0F).rotateY(60.0F);
	/** From 1.8.9's place at the end of an arm to the newer game's. */
	private static final Pose HAND = new Pose().translate(0.0625F, -0.4375F, -0.0625F).rotateX(-90.0F).rotateY(180.0F)
			.translate(0.0625F, 0.125F, -0.625F);

	private static final Matrix4f GUI_DISPLAY = display(15.0F, -25.0F, -5.0F, 2.0F, 3.0F, 0.0F, 0.65F);
	private static final Matrix4f GROUND_DISPLAY = display(0.0F, 0.0F, 0.0F, 2.0F, 4.0F, 2.0F, 0.25F);

	private static final Matrix4f FIRST_PERSON = own(display(0.0F, 180.0F, 5.0F, -10.0F, 1.75F, -10.0F, 1.25F));
	private static final Matrix4f FIRST_PERSON_LEFT = own(display(0.0F, 180.0F, 5.0F, 10.0F, 0.0F, -10.0F, 1.25F));
	private static final Matrix4f FIRST_PERSON_BLOCKING = ownBlocking(display(0.0F, 180.0F, -5.0F, -15.0F, 3.25F, -11.0F, 1.25F));
	private static final Matrix4f FIRST_PERSON_LEFT_BLOCKING = ownBlocking(display(0.0F, 180.0F, -5.0F, 5.0F, 5.0F, -11.0F, 1.25F));
	private static final Matrix4f THIRD_PERSON = inHand(display(0.0F, 90.0F, 0.0F, 10.0F, 6.0F, -4.0F, 1.0F));
	private static final Matrix4f THIRD_PERSON_LEFT = inHand(display(0.0F, 90.0F, 0.0F, 10.0F, 6.0F, 12.0F, 1.0F));
	private static final Matrix4f THIRD_PERSON_BLOCKING = inHand(display(45.0F, 155.0F, 0.0F, -3.49F, 11.0F, -2.0F, 1.0F));
	private static final Matrix4f THIRD_PERSON_LEFT_BLOCKING = inHand(display(45.0F, 155.0F, 0.0F, 11.51F, 7.0F, 2.5F, 1.0F));
	private static final Matrix4f GUI = place(new Pose(), GUI_DISPLAY);
	/** 1.8.9 turns flat items in frames around. */
	private static final Matrix4f FIXED = place(new Pose().rotateY(180.0F), display(0.0F, 180.0F, 0.0F, -4.5F, 4.5F, -5.0F, 0.55F));
	private static final Matrix4f GROUND = ground();
	private static final Matrix4f ELSEWHERE = place(new Pose(), new Pose().matrix());

	/** The directions that the light in the interface comes from ({@code Lighting.Entry.ITEMS_FLAT}). */
	private static final Vector3f[] GUI_LIGHTS = {light(0.2F, 1.0F, -0.7F), light(-0.2F, 1.0F, 0.7F)};
	private static final float DIRECT_LIGHT = 0.6F;
	private static final float AMBIENT_LIGHT = 0.4F;

	private ShieldPlaces() {
	}

	/** The transform that 1.8.9 has to apply to a shield in {@code view}. */
	static Matrix4f of(final TransformType view, final boolean isLeft, final boolean isBlocking) {
		switch (view) {
			case FIRST_PERSON:
				return isBlocking ? isLeft ? FIRST_PERSON_LEFT_BLOCKING : FIRST_PERSON_BLOCKING : isLeft ? FIRST_PERSON_LEFT : FIRST_PERSON;
			case THIRD_PERSON:
				return isBlocking ? isLeft ? THIRD_PERSON_LEFT_BLOCKING : THIRD_PERSON_BLOCKING : isLeft ? THIRD_PERSON_LEFT : THIRD_PERSON;
			case GUI:
				return GUI;
			case GROUND:
				return GROUND;
			case FIXED:
				return FIXED;
			default:
				return ELSEWHERE;
		}
	}

	/** How bright a side with a normal is in the interface, where 1.8.9 draws flat items without light. */
	static Function<Vector3f, Float> guiLight() {
		return normal -> {
			Vector3f turned = new Vector3f(normal);
			GUI_DISPLAY.transform(turned);
			turned.normalize();
			// The interface's y points down.
			turned.y = -turned.y;
			float direct = Math.max(0.0F, GUI_LIGHTS[0].dot(turned)) + Math.max(0.0F, GUI_LIGHTS[1].dot(turned));
			return Math.min(1.0F, direct * DIRECT_LIGHT + AMBIENT_LIGHT);
		};
	}

	private static Vector3f light(final float x, final float y, final float z) {
		Vector3f direction = new Vector3f(x, y, z);
		direction.normalize();
		new Pose().rotateY(-22.5F).rotateX(135.0F).matrix().transform(direction);
		return direction;
	}

	/** A place as the files of the newer game give it, with the translation in pixels. */
	private static Matrix4f display(final float rotationX, final float rotationY, final float rotationZ, final float x, final float y,
			final float z, final float scale) {
		return new Pose().translate(x * PIXEL, y * PIXEL, z * PIXEL).rotateX(rotationX).rotateY(rotationY).rotateZ(rotationZ).scale(scale)
				.matrix();
	}

	private static Matrix4f own(final Matrix4f display) {
		return place(OWN_ARM, display);
	}

	private static Matrix4f ownBlocking(final Matrix4f display) {
		return place(new Pose().undo(BLOCKING_ARM).multiply(OWN_ARM.matrix()), display);
	}

	private static Matrix4f inHand(final Matrix4f display) {
		return place(HAND, display);
	}

	/** Goes from 1.8.9's frame to the newer one, and then to {@code display}. */
	private static Matrix4f place(final Pose frame, final Matrix4f display) {
		return new Pose().scale(1.0F / FLAT_SCALE).multiply(frame.matrix()).multiply(display).scale(1.0F / MODEL_SCALE).matrix();
	}

	/** 1.8.9 does not draw flat items larger that lie on the ground. */
	private static Matrix4f ground() {
		Matrix4f model = new Pose().multiply(GROUND_DISPLAY).translate(-0.5F, -0.5F, -0.5F).matrix();
		return new Pose().translate(0.0F, DROPPED_GAP - ShieldShape.lowest(model) - DROPPED_HEIGHT, 0.0F).multiply(GROUND_DISPLAY)
				.scale(1.0F / MODEL_SCALE).matrix();
	}
}
