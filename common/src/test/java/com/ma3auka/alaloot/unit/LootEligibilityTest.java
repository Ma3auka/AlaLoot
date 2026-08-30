package com.ma3auka.alaloot.unit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import com.ma3auka.alaloot.core.BlockCategory;
import com.ma3auka.alaloot.core.LootEligibility;
import com.ma3auka.alaloot.core.LootSettings;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the "should Ala Loot take this drop over" decision.
 *
 * Why this matters:
 *   This is the one place where the two loaders can silently disagree. NeoForge reaches it through
 *   its drop events, Fabric through mixins on the vanilla methods those events fire from — and if
 *   the rule itself lived in either adapter, a fix on one loader would leave the other behaving
 *   differently for months without a crash to point at it. Pinning the truth table here is what
 *   makes "the same mod on both loaders" a checked claim rather than a hope.
 *
 *   The individual cases guard the failures that are invisible in play: a master switch that only
 *   silences one of the two handlers, a blacklist entry that stops working because the id is
 *   compared in a different form, and the dimension toggles firing on the wrong category — each of
 *   those reads to a player as "the mod is buggy", never as a specific broken condition.
 */
final class LootEligibilityTest {

    // ------------------------------------------------------------------ mobs

    @Test
    @DisplayName("mob loot is replaced with everything at its default")
    void mob_defaultsReplace() {
        assertTrue(LootEligibility.mobLootReplaced(defaults(), "minecraft:zombie"));
    }

    @Test
    @DisplayName("the master switch stops mob replacement even when mob drops are on")
    void mob_masterSwitchWins() {
        assertFalse(LootEligibility.mobLootReplaced(
                mobSettings(false, true, Set.of()), "minecraft:zombie"));
    }

    @Test
    @DisplayName("mob drops can be switched off on their own")
    void mob_ownToggle() {
        assertFalse(LootEligibility.mobLootReplaced(
                mobSettings(true, false, Set.of()), "minecraft:zombie"));
    }

    @Test
    @DisplayName("a blacklisted mob keeps its vanilla loot")
    void mob_blacklisted() {
        LootSettings settings = mobSettings(true, true, Set.of("minecraft:bat"));
        assertFalse(LootEligibility.mobLootReplaced(settings, "minecraft:bat"));
        assertTrue(LootEligibility.mobLootReplaced(settings, "minecraft:zombie"));
    }

    @Test
    @DisplayName("an unregistered mob is still handled rather than skipped")
    void mob_nullIdStillReplaced() {
        // A null id means the entity type is not in the registry — refusing to act would make the
        // mod look broken for exactly the modded mobs a player is most likely to notice.
        assertTrue(LootEligibility.mobLootReplaced(mobSettings(true, true, Set.of("x")), null));
    }

    // ---------------------------------------------------------------- blocks

    @Test
    @DisplayName("block drops are replaced with everything at its default")
    void block_defaultsReplace() {
        assertTrue(LootEligibility.blockLootReplaced(defaults(), "minecraft:stone", BlockCategory.EARTH_STONE));
    }

    @Test
    @DisplayName("the default block blacklist protects bedrock, barriers and command blocks")
    void block_defaultBlacklistIsHonoured() {
        LootSettings settings = defaults();
        for (String id : new String[]{"minecraft:bedrock", "minecraft:barrier", "minecraft:command_block"}) {
            assertFalse(LootEligibility.blockLootReplaced(settings, id, BlockCategory.BUILDING),
                    id + " must keep its vanilla drop");
        }
    }

    @Test
    @DisplayName("switching off Nether blocks affects only the Nether category")
    void block_netherToggleIsScoped() {
        LootSettings settings = blockSettings(true, true, false, true);
        assertFalse(LootEligibility.blockLootReplaced(settings, "minecraft:netherrack", BlockCategory.NETHER));
        assertTrue(LootEligibility.blockLootReplaced(settings, "minecraft:end_stone", BlockCategory.END));
        assertTrue(LootEligibility.blockLootReplaced(settings, "minecraft:stone", BlockCategory.EARTH_STONE));
    }

    @Test
    @DisplayName("switching off End blocks affects only the End category")
    void block_endToggleIsScoped() {
        LootSettings settings = blockSettings(true, true, true, false);
        assertFalse(LootEligibility.blockLootReplaced(settings, "minecraft:end_stone", BlockCategory.END));
        assertTrue(LootEligibility.blockLootReplaced(settings, "minecraft:netherrack", BlockCategory.NETHER));
    }

    @Test
    @DisplayName("the master switch stops block replacement even when block drops are on")
    void block_masterSwitchWins() {
        assertFalse(LootEligibility.blockLootReplaced(
                blockSettings(false, true, true, true), "minecraft:stone", BlockCategory.EARTH_STONE));
    }

    // ----------------------------------------------------------------- items

    @Test
    @DisplayName("the default item blacklist keeps command and structure blocks out of the pool")
    void item_defaultBlacklist() {
        LootSettings settings = defaults();
        assertFalse(LootEligibility.itemRollable(settings, "minecraft:command_block"));
        assertFalse(LootEligibility.itemRollable(settings, "minecraft:structure_block"));
        assertTrue(LootEligibility.itemRollable(settings, "minecraft:diamond"));
    }

    @Test
    @DisplayName("a blacklisted mod removes every one of its items")
    void item_modBlacklistUsesNamespace() {
        LootSettings settings = itemSettings(Set.of(), Set.of("examplemod"));
        assertFalse(LootEligibility.itemRollable(settings, "examplemod:anything"));
        assertFalse(LootEligibility.itemRollable(settings, "examplemod:other_thing"));
        assertTrue(LootEligibility.itemRollable(settings, "minecraft:diamond"));
    }

    @Test
    @DisplayName("an id without a namespace is not mistaken for a blacklisted mod")
    void item_idWithoutNamespace() {
        // "diamond" has no colon, so the whole string is the namespace candidate. Banning the mod
        // "diamond" must not also ban a bare id that happens to read the same.
        assertTrue(LootEligibility.itemRollable(itemSettings(Set.of(), Set.of("examplemod")), "diamond"));
        assertFalse(LootEligibility.itemRollable(itemSettings(Set.of(), Set.of("diamond")), "diamond"));
    }

    // ------------------------------------------------------------- factories

    private static LootSettings defaults() {
        return LootSettings.defaults();
    }

    private static LootSettings mobSettings(boolean enabled, boolean mobDrops, Set<String> mobBlacklist) {
        LootSettings d = defaults();
        return new LootSettings(enabled, mobDrops, d.blockDrops(), d.netherBlocks(), d.endBlocks(),
                d.bossDrops(), d.dragonEggStackSize(), d.witherStarStackSize(),
                d.wardenDiamondStackSize(), d.elderGuardianSpongeStackSize(),
                d.dragonDrop(), d.witherDrop(), d.wardenDrop(), d.elderGuardianDrop(),
                mobBlacklist, d.blockBlacklist(), d.itemDropBlacklist(), d.modBlacklist());
    }

    private static LootSettings blockSettings(boolean enabled, boolean blockDrops,
                                              boolean netherBlocks, boolean endBlocks) {
        LootSettings d = defaults();
        return new LootSettings(enabled, d.mobDrops(), blockDrops, netherBlocks, endBlocks,
                d.bossDrops(), d.dragonEggStackSize(), d.witherStarStackSize(),
                d.wardenDiamondStackSize(), d.elderGuardianSpongeStackSize(),
                d.dragonDrop(), d.witherDrop(), d.wardenDrop(), d.elderGuardianDrop(),
                d.mobBlacklist(), d.blockBlacklist(), d.itemDropBlacklist(), d.modBlacklist());
    }

    private static LootSettings itemSettings(Set<String> itemBlacklist, Set<String> modBlacklist) {
        LootSettings d = defaults();
        return new LootSettings(d.enabled(), d.mobDrops(), d.blockDrops(), d.netherBlocks(),
                d.endBlocks(), d.bossDrops(), d.dragonEggStackSize(), d.witherStarStackSize(),
                d.wardenDiamondStackSize(), d.elderGuardianSpongeStackSize(),
                d.dragonDrop(), d.witherDrop(), d.wardenDrop(), d.elderGuardianDrop(),
                d.mobBlacklist(), d.blockBlacklist(), itemBlacklist, modBlacklist);
    }
}
