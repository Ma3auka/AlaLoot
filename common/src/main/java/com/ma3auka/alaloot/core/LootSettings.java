package com.ma3auka.alaloot.core;

import java.util.Set;

/**
 * An immutable snapshot of the config, rebuilt once per reload.
 *
 * <p>Every handler reads this record instead of asking the loader's config machinery, so breaking a
 * block or killing a mob never touches file-backed storage on the hot path — and both loaders run
 * against exactly the same values.
 *
 * @param enabled                     master switch; false leaves vanilla loot untouched everywhere
 * @param mobDrops                    replace mob loot with a random item
 * @param blockDrops                  replace block drops with a random item
 * @param netherBlocks                include blocks classified as Nether
 * @param endBlocks                   include blocks classified as End
 * @param bossDrops                   bosses pay a fixed stack instead of rolling the random table
 * @param dragonEggStackSize          eggs dropped by the Ender Dragon
 * @param witherStarStackSize         nether stars dropped by the Wither
 * @param wardenDiamondStackSize      diamonds dropped by the Warden
 * @param elderGuardianSpongeStackSize sponges dropped by an Elder Guardian
 * @param dragonDrop                  Ender Dragon pays out
 * @param witherDrop                  Wither pays out
 * @param wardenDrop                  Warden pays out
 * @param elderGuardianDrop           Elder Guardian pays out
 * @param mobBlacklist                entity ids that keep their vanilla loot
 * @param blockBlacklist              block ids that keep their vanilla drops
 * @param itemDropBlacklist           item ids that never appear as a random drop
 * @param modBlacklist                mod ids whose items never appear as a random drop
 */
public record LootSettings(
        boolean enabled,
        boolean mobDrops,
        boolean blockDrops,
        boolean netherBlocks,
        boolean endBlocks,
        boolean bossDrops,
        int dragonEggStackSize,
        int witherStarStackSize,
        int wardenDiamondStackSize,
        int elderGuardianSpongeStackSize,
        boolean dragonDrop,
        boolean witherDrop,
        boolean wardenDrop,
        boolean elderGuardianDrop,
        Set<String> mobBlacklist,
        Set<String> blockBlacklist,
        Set<String> itemDropBlacklist,
        Set<String> modBlacklist) {

    /** The values the mod runs on before any config file has been read. */
    public static LootSettings defaults() {
        return ConfigOption.defaults();
    }
}
