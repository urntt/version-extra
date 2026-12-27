package com.urntt.versionextra.client.item;

import com.google.common.collect.ImmutableMap;
import com.urntt.versionextra.client.spear.SpearLooks;
import com.urntt.versionextra.client.trident.TridentLooks;
import com.urntt.versionextra.spear.SpearKind;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import javax.vecmath.Matrix4f;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** The items that are flat pictures in the interface, on the ground, and in frames, but not in hands: see {@link InHandModel}. */
public final class HeldShapes {
	/** What the file with the shape is called after the name of the item. */
	private static final String SHAPE = "_in_hand";
	private static final Matrix4f AS_IT_IS = new Matrix4f();
	/** Where the files of the newer game have them. */
	private static final Map<String, Function<TransformType, Matrix4f>> PLACES = new HashMap<>();

	static {
		AS_IT_IS.setIdentity();
		Map<TransformType, Matrix4f> spyglass = ImmutableMap.of(
				TransformType.FIRST_PERSON, NewerPlaces.own(AS_IT_IS),
				TransformType.THIRD_PERSON, NewerPlaces.inHand(NewerPlaces.display(0.0F, 0.0F, 0.0F, 0.0F, -2.0F, 0.0F, 1.0F)),
				TransformType.HEAD, NewerPlaces.onHead(NewerPlaces.display(90.0F, 0.0F, 0.0F, 0.0F, 0.0F, -16.0F, 1.6F)));
		PLACES.put("spyglass", spyglass::get);
		PLACES.put("trident", TridentLooks::place);
		for (SpearKind kind : SpearKind.values()) {
			PLACES.put(kind.item(), SpearLooks::place);
		}
	}

	/** Every model that the item {@code name} needs. */
	static ModelResourceLocation[] models(final String name) {
		ModelResourceLocation picture = ItemModels.of(name);
		return PLACES.containsKey(name) ? new ModelResourceLocation[] {picture, ItemModels.of(name + SHAPE)}
				: new ModelResourceLocation[] {picture};
	}

	@SubscribeEvent
	public void onModels(final ModelBakeEvent event) {
		PLACES.forEach((name, places) -> {
			IBakedModel picture = event.modelRegistry.getObject(ItemModels.of(name));
			IBakedModel shape = event.modelRegistry.getObject(ItemModels.of(name + SHAPE));
			event.modelRegistry.putObject(ItemModels.of(name), new InHandModel(picture, shape, places));
		});
	}
}
