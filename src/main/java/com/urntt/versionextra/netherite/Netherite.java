package com.urntt.versionextra.netherite;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.horse.HorseArmor;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.spear.SpearKind;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.UUID;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** What everything made of netherite has in common ({@code ToolMaterial.NETHERITE}, {@code ArmorMaterials.NETHERITE}). */
public final class Netherite {
	private static final String NAME = "NETHERITE";
	/** Faster and stronger than diamond, but no other blocks need it. */
	public static final Item.ToolMaterial TOOLS = EnumHelper.addToolMaterial(NAME, Item.ToolMaterial.EMERALD.getHarvestLevel(), 2031, 9.0F, 4.0F, 15);
	/** What the pieces protect from is that of diamond. */
	public static final ItemArmor.ArmorMaterial ARMOR = EnumHelper.addArmorMaterial(NAME, VersionExtraMod.MOD_ID + ":netherite", 37,
			new int[] {3, 8, 6, 3}, 15);
	private static final Set<Item> FIREPROOF = Collections.newSetFromMap(new IdentityHashMap<>());
	/** Where an entity's equipment has the armor. */
	private static final int FEET = 1;
	private static final int HEAD = 4;
	private static final UUID RESISTANCE_ID = UUID.fromString("a8b5e3a4-2f0c-4d6b-9f57-5b8f6d1f0c3e");
	/** How much of a push each piece takes away. */
	public static final double RESISTANCE = 0.1;

	private Netherite() {
	}

	/** Called when all items exist. */
	public static void register() {
		TOOLS.setRepairItem(new ItemStack(ExtraItems.NETHERITE_INGOT));
		ARMOR.customCraftingMaterial = ExtraItems.NETHERITE_INGOT;
		Collections.addAll(FIREPROOF, Item.getItemFromBlock(ExtraBlocks.ANCIENT_DEBRIS), Item.getItemFromBlock(ExtraBlocks.NETHERITE_BLOCK),
				ExtraItems.NETHERITE_SCRAP, ExtraItems.NETHERITE_INGOT, ExtraItems.NETHERITE_SWORD, ExtraItems.NETHERITE_SHOVEL,
				ExtraItems.NETHERITE_PICKAXE, ExtraItems.NETHERITE_AXE, ExtraItems.NETHERITE_HOE, ExtraItems.NETHERITE_HELMET,
				ExtraItems.NETHERITE_CHESTPLATE, ExtraItems.NETHERITE_LEGGINGS, ExtraItems.NETHERITE_BOOTS, ExtraItems.NETHERITE_HORSE_ARMOR,
				ExtraItems.spear(SpearKind.NETHERITE));
	}

	/** Whether {@code stack} neither burns nor melts. */
	public static boolean isFireproof(final ItemStack stack) {
		return stack != null && FIREPROOF.contains(stack.getItem());
	}

	/** Whether {@code item} is a piece of armor made of netherite. */
	public static boolean isArmor(final Item item) {
		return item instanceof ItemArmor && ((ItemArmor) item).getArmorMaterial() == ARMOR;
	}

	/** Lets everyone who wears netherite resist pushes. Vanilla would also count armor that is only held. */
	public static final class Wearers {
		@SubscribeEvent
		public void onUpdate(final LivingEvent.LivingUpdateEvent event) {
			EntityLivingBase entity = event.entityLiving;
			if (entity.worldObj.isRemote) {
				return;
			}
			IAttributeInstance resistance = entity.getEntityAttribute(SharedMonsterAttributes.knockbackResistance);
			AttributeModifier before = resistance.getModifier(RESISTANCE_ID);
			double amount = pieces(entity) * RESISTANCE;
			if ((before == null ? 0.0 : before.getAmount()) == amount) {
				return;
			}
			if (before != null) {
				resistance.removeModifier(before);
			}
			if (amount > 0.0) {
				// It is worked out anew when the entity is loaded, and is no part of a world without the mod.
				resistance.applyModifier(new AttributeModifier(RESISTANCE_ID, "Netherite armor", amount, 0).setSaved(false));
			}
		}

		private static int pieces(final EntityLivingBase entity) {
			if (entity instanceof EntityHorse) {
				return ((EntityHorse) entity).getHorseArmorIndexSynced() == HorseArmor.NETHERITE.index() ? 1 : 0;
			}
			int pieces = 0;
			for (int slot = FEET; slot <= HEAD; slot++) {
				ItemStack stack = entity.getEquipmentInSlot(slot);
				if (stack != null && isArmor(stack.getItem())) {
					pieces++;
				}
			}
			return pieces;
		}
	}
}
