package com.urntt.versionextra.block;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.amethyst.BlockAmethyst;
import com.urntt.versionextra.amethyst.BlockAmethystCluster;
import com.urntt.versionextra.amethyst.BlockBuddingAmethyst;
import com.urntt.versionextra.barrel.BlockBarrel;
import com.urntt.versionextra.barrel.TileEntityBarrel;
import com.urntt.versionextra.campfire.BlockCampfire;
import com.urntt.versionextra.campfire.TileEntityCampfire;
import com.urntt.versionextra.concrete.BlockConcrete;
import com.urntt.versionextra.concrete.BlockConcretePowder;
import com.urntt.versionextra.furnace.BlockFastFurnace;
import com.urntt.versionextra.furnace.FastFurnace;
import com.urntt.versionextra.furnace.TileEntityFastFurnace;
import com.urntt.versionextra.grindstone.BlockGrindstone;
import com.urntt.versionextra.mace.BlockHeavyCore;
import com.urntt.versionextra.magma.BlockMagma;
import com.urntt.versionextra.netherite.BlockOfNetherite;
import com.urntt.versionextra.observer.BlockObserver;
import com.urntt.versionextra.ore.BlockOfRawOre;
import com.urntt.versionextra.shulker.BlockShulkerBox;
import com.urntt.versionextra.shulker.ItemShulkerBox;
import com.urntt.versionextra.shulker.TileEntityShulkerBox;
import com.urntt.versionextra.smithing.BlockSmithingTable;
import com.urntt.versionextra.sound.ExtraSounds;
import com.urntt.versionextra.stonecutter.BlockStonecutter;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemCloth;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** The mod's blocks. */
public final class ExtraBlocks {
	private static final Map<String, Block> ALL = new LinkedHashMap<>();
	private static final Set<Block> COLORED = new HashSet<>();
	/** 1.8.9 multiplies what is set by 3 and divides it by 5 for what 26.4.1 calls the resistance to explosions. */
	private static final float RESISTANCE = 5.0F / 3.0F;
	public static final Block GRINDSTONE = add("grindstone", new BlockGrindstone(), 2.0F, 6.0F);
	public static final Block SMITHING_TABLE = add("smithing_table", new BlockSmithingTable(), 2.5F, 2.5F);
	public static final Block ANCIENT_DEBRIS = add("ancient_debris", new BlockOfNetherite(ExtraSounds.ANCIENT_DEBRIS_BLOCK, false), 30.0F, 1200.0F);
	public static final Block NETHERITE_BLOCK = add("netherite_block", new BlockOfNetherite(ExtraSounds.NETHERITE_BLOCK, true), 50.0F, 1200.0F);
	public static final Block RAW_IRON_BLOCK = add("raw_iron_block", new BlockOfRawOre(MapColor.sandColor, Item.ToolMaterial.STONE), 5.0F, 6.0F);
	public static final Block RAW_COPPER_BLOCK = add("raw_copper_block", new BlockOfRawOre(MapColor.adobeColor, Item.ToolMaterial.STONE), 5.0F, 6.0F);
	public static final Block RAW_GOLD_BLOCK = add("raw_gold_block", new BlockOfRawOre(MapColor.goldColor, Item.ToolMaterial.IRON), 5.0F, 6.0F);

	public static final Block CONCRETE = addColored("concrete", new BlockConcrete(), 1.8F, 1.8F);
	public static final Block CONCRETE_POWDER = addColored("concrete_powder", new BlockConcretePowder(), 0.5F, 0.5F);
	private static final Map<EnumDyeColor, Block> GLAZED_TERRACOTTA = new EnumMap<>(EnumDyeColor.class);
	public static final Block BARREL = add("barrel", new BlockBarrel(), 2.5F, 2.5F);
	public static final Block AMETHYST_BLOCK = add("amethyst_block", new BlockAmethyst(), 1.5F, 1.5F);
	public static final Block BUDDING_AMETHYST = add("budding_amethyst", new BlockBuddingAmethyst(), 1.5F, 1.5F);
	public static final Block SMALL_AMETHYST_BUD = add("small_amethyst_bud",
			new BlockAmethystCluster(3, 8, 1, ExtraSounds.SMALL_AMETHYST_BUD), 1.5F, 1.5F);
	public static final Block MEDIUM_AMETHYST_BUD = add("medium_amethyst_bud",
			new BlockAmethystCluster(4, 10, 2, ExtraSounds.MEDIUM_AMETHYST_BUD), 1.5F, 1.5F);
	public static final Block LARGE_AMETHYST_BUD = add("large_amethyst_bud",
			new BlockAmethystCluster(5, 10, 4, ExtraSounds.LARGE_AMETHYST_BUD), 1.5F, 1.5F);
	public static final Block AMETHYST_CLUSTER = add("amethyst_cluster",
			new BlockAmethystCluster(7, 10, 5, ExtraSounds.AMETHYST_CLUSTER), 1.5F, 1.5F);
	public static final Block TINTED_GLASS = add("tinted_glass", new BlockTintedGlass(), 0.3F, 0.3F);
	public static final Block MAGMA_BLOCK = add("magma_block", new BlockMagma(), 0.5F, 0.5F);
	public static final Block OBSERVER = add("observer", new BlockObserver(), 3.0F, 3.0F);
	public static final Block BLAST_FURNACE = add("blast_furnace", new BlockFastFurnace(FastFurnace.BLAST_FURNACE), 3.5F, 3.5F);
	public static final Block SMOKER = add("smoker", new BlockFastFurnace(FastFurnace.SMOKER), 3.5F, 3.5F);
	public static final Block CAMPFIRE = add("campfire", new BlockCampfire(), 2.0F, 2.0F);
	public static final Block STONECUTTER = add("stonecutter", new BlockStonecutter(), 3.5F, 3.5F);
	public static final Block HEAVY_CORE = add("heavy_core", new BlockHeavyCore(), 10.0F, 1200.0F);
	/** The one without a color is not in it. */
	private static final Map<EnumDyeColor, Block> SHULKER_BOXES = new EnumMap<>(EnumDyeColor.class);
	private static final Block SHULKER_BOX = add("shulker_box", new BlockShulkerBox(null), 2.0F, 2.0F);

	static {
		for (EnumDyeColor color : EnumDyeColor.values()) {
			GLAZED_TERRACOTTA.put(color, add(Dyes.newerName(color) + "_glazed_terracotta", new BlockGlazedTerracotta(color), 1.4F, 1.4F));
			SHULKER_BOXES.put(color, add(Dyes.newerName(color) + "_shulker_box", new BlockShulkerBox(color), 2.0F, 2.0F));
		}
	}

	private ExtraBlocks() {
	}

	private static Block add(final String name, final Block block, final float hardness, final float resistance) {
		block.setUnlocalizedName(VersionExtraMod.MOD_ID + "." + name);
		block.setHardness(hardness);
		block.setResistance(resistance * RESISTANCE);
		ALL.put(name, block);
		return block;
	}

	/** Adds a block whose 16 colors are its metadata. */
	private static Block addColored(final String name, final Block block, final float hardness, final float resistance) {
		COLORED.add(block);
		return add(name, block, hardness, resistance);
	}

	/** Registers the blocks with an item for each. */
	public static void register() {
		ALL.forEach((name, block) -> GameRegistry.registerBlock(block, itemOf(block), name));
		GameRegistry.registerTileEntity(TileEntityBarrel.class, VersionExtraMod.MOD_ID + ":barrel");
		GameRegistry.registerTileEntity(TileEntityFastFurnace.class, VersionExtraMod.MOD_ID + ":fast_furnace");
		GameRegistry.registerTileEntity(TileEntityCampfire.class, VersionExtraMod.MOD_ID + ":campfire");
		GameRegistry.registerTileEntity(TileEntityShulkerBox.class, VersionExtraMod.MOD_ID + ":shulker_box");
	}

	private static Class<? extends ItemBlock> itemOf(final Block block) {
		if (block instanceof BlockShulkerBox) {
			return ItemShulkerBox.class;
		}
		return isColored(block) ? ItemCloth.class : ItemBlock.class;
	}

	/** Whether the metadata of {@code block} is a color, which its item names. */
	public static boolean isColored(final Block block) {
		return COLORED.contains(block);
	}

	public static Block glazedTerracotta(final EnumDyeColor color) {
		return GLAZED_TERRACOTTA.get(color);
	}

	/** The shulker box of {@code color}, or the one without a color for {@code null}. */
	public static Block shulkerBox(final EnumDyeColor color) {
		return color == null ? SHULKER_BOX : SHULKER_BOXES.get(color);
	}

	/** Every block by its name, without the mod's id. */
	public static Map<String, Block> all() {
		return Collections.unmodifiableMap(ALL);
	}
}
