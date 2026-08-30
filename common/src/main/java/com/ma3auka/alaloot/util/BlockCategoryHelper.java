package com.ma3auka.alaloot.util;

import com.ma3auka.alaloot.core.BlockCategory;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sorts a block into one of the {@link BlockCategory} families.
 *
 * <p>Name matching rather than tags for the dimension families on purpose: there is no vanilla tag
 * for "belongs to the Nether", and matching the id keeps modded blocks that follow the usual naming
 * in the same bucket as the vanilla ones they sit next to.
 */
public final class BlockCategoryHelper {

    private BlockCategoryHelper() {}

    public static BlockCategory classify(BlockState state) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String path = id == null ? "" : id.getPath();

        // End first: several End blocks also match Nether-ish words further down.
        if (path.contains("end") || path.contains("chorus") || path.contains("purpur") || path.contains("shulker")) {
            return BlockCategory.END;
        }
        if (path.contains("nether") || path.contains("blaze") || path.contains("crimson")
                || path.contains("warped") || path.contains("basalt") || path.contains("soul")
                || path.contains("magma")) {
            return BlockCategory.NETHER;
        }
        // Only three per-metal ore tags survive in 26.2 — coal, diamond, emerald, lapis and
        // redstone no longer have one. The name check is what actually covers the rest, including
        // every deepslate variant and modded ores that follow the convention.
        if (state.is(BlockTags.IRON_ORES) || state.is(BlockTags.GOLD_ORES)
                || state.is(BlockTags.COPPER_ORES) || path.endsWith("_ore")) {
            return BlockCategory.ORE;
        }
        // BlockTags.SAPLINGS is gone in 26.2 as well, hence the name check next to the tags.
        if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS)
                || state.is(BlockTags.CROPS) || path.contains("sapling")
                || path.contains("grass") || path.contains("mushroom") || path.contains("moss")
                || path.contains("vine") || path.contains("fern") || path.contains("kelp")) {
            return BlockCategory.WOOD_NATURE;
        }
        if (path.contains("dirt") || path.contains("sand") || path.contains("gravel")
                || path.contains("clay") || path.contains("stone") || path.contains("cobble")
                || path.contains("deepslate") || path.contains("granite") || path.contains("diorite")
                || path.contains("andesite") || path.contains("tuff") || path.contains("snow")
                || path.contains("ice")) {
            return BlockCategory.EARTH_STONE;
        }
        return BlockCategory.BUILDING;
    }
}
