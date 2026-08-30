package com.ma3auka.alaloot.core;

/**
 * Decides whether AlaLoot takes over a drop at all — the whole "should we interfere" question in
 * one place, and deliberately free of any Minecraft import so JUnit can load it without a game.
 *
 * <p>The caller has already resolved the registry id and, for blocks, the category; everything left
 * is a comparison against the config. Keeping it here rather than inline in the handlers is what
 * lets both loaders be checked by the same tests instead of by playing the game twice.
 */
public final class LootEligibility {

    private LootEligibility() {}

    /**
     * True when a mob kill should have its loot replaced.
     *
     * @param entityId registry id of the victim, e.g. {@code minecraft:zombie}; null when unknown
     */
    public static boolean mobLootReplaced(LootSettings settings, String entityId) {
        if (!settings.enabled()) return false;
        if (!settings.mobDrops()) return false;
        return entityId == null || !settings.mobBlacklist().contains(entityId);
    }

    /**
     * True when a block break should have its drops replaced.
     *
     * @param blockId  registry id of the block, e.g. {@code minecraft:stone}; null when unknown
     * @param category which dimension family the block belongs to
     */
    public static boolean blockLootReplaced(LootSettings settings, String blockId, BlockCategory category) {
        if (!settings.enabled()) return false;
        if (!settings.blockDrops()) return false;
        if (blockId != null && settings.blockBlacklist().contains(blockId)) return false;
        if (category == BlockCategory.NETHER && !settings.netherBlocks()) return false;
        if (category == BlockCategory.END && !settings.endBlocks()) return false;
        return true;
    }

    /**
     * True when an item may be rolled as a random drop.
     *
     * <p>Both blacklists are checked here rather than only while the pool is built, so a caller
     * that reaches for a single item is filtered by the same rule as the pool.
     *
     * @param itemId registry id of the item, e.g. {@code minecraft:diamond}; null when unknown
     */
    public static boolean itemRollable(LootSettings settings, String itemId) {
        if (itemId == null) return true;
        if (settings.itemDropBlacklist().contains(itemId)) return false;
        int separator = itemId.indexOf(':');
        String namespace = separator < 0 ? itemId : itemId.substring(0, separator);
        return !settings.modBlacklist().contains(namespace);
    }
}
