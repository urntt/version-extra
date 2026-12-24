package com.urntt.versionextra.block;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.grindstone.BlockGrindstone;
import com.urntt.versionextra.netherite.BlockOfNetherite;
import com.urntt.versionextra.smithing.BlockSmithingTable;
import com.urntt.versionextra.sound.ExtraSounds;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** The mod's blocks. */
public final class ExtraBlocks {
	private static final Map<String, Block> ALL = new LinkedHashMap<>();
	/** 1.8.9 multiplies what is set by 3 and divides it by 5 for what 26.4.1 calls the resistance to explosions. */
	private static final float RESISTANCE = 5.0F / 3.0F;
	public static final Block GRINDSTONE = add("grindstone", new BlockGrindstone(), 2.0F, 6.0F);
	public static final Block SMITHING_TABLE = add("smithing_table", new BlockSmithingTable(), 2.5F, 2.5F);
	public static final Block ANCIENT_DEBRIS = add("ancient_debris", new BlockOfNetherite(ExtraSounds.ANCIENT_DEBRIS_BLOCK, false), 30.0F, 1200.0F);
	public static final Block NETHERITE_BLOCK = add("netherite_block", new BlockOfNetherite(ExtraSounds.NETHERITE_BLOCK, true), 50.0F, 1200.0F);

	private ExtraBlocks() {
	}

	private static Block add(final String name, final Block block, final float hardness, final float resistance) {
		block.setUnlocalizedName(VersionExtraMod.MOD_ID + "." + name);
		block.setHardness(hardness);
		block.setResistance(resistance * RESISTANCE);
		ALL.put(name, block);
		return block;
	}

	/** Registers the blocks with an item for each. */
	public static void register() {
		ALL.forEach((name, block) -> GameRegistry.registerBlock(block, name));
	}

	/** Every block by its name, without the mod's id. */
	public static Map<String, Block> all() {
		return Collections.unmodifiableMap(ALL);
	}
}
