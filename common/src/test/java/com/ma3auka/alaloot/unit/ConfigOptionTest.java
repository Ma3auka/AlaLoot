package com.ma3auka.alaloot.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.ma3auka.alaloot.core.ConfigOption;
import com.ma3auka.alaloot.core.LootSettings;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the shared config declaration.
 *
 * Why this matters:
 *   Both loaders build their storage by walking {@code ConfigOption.ALL}, so anything wrong in this
 *   list is wrong in both jars at once — and wrong in a way no compiler sees. An option declared
 *   but left out of the list simply never appears in either config file; a duplicated section/key
 *   pair silently overwrites its twin; a list default handed out by reference lets one
 *   {@code /alaloot blacklist add} rewrite what "default" means for the rest of the run.
 *
 *   The defaults are asserted against the documented behaviour of the mod, because they are the
 *   settings almost every player actually runs — a wrong default ships as "the mod does not work".
 */
final class ConfigOptionTest {

    @Test
    @DisplayName("every declared option is present in ALL exactly once")
    void all_hasNoDuplicatePaths() {
        Set<String> seen = new HashSet<>();
        for (ConfigOption option : ConfigOption.ALL) {
            assertTrue(seen.add(option.path()), "duplicate config path: " + option.path());
        }
        assertEquals(ConfigOption.ALL.size(), seen.size());
    }

    @Test
    @DisplayName("options are grouped, so each section is opened once when a spec is built")
    void all_sectionsAreContiguous() {
        // The NeoForge backend pushes a section when it changes and pops the previous one. If the
        // same section reappeared later in the list it would be opened twice, and the second group
        // of keys would land in a nested section of the same name.
        Set<String> closed = new HashSet<>();
        String open = null;
        for (ConfigOption option : ConfigOption.ALL) {
            if (option.section.equals(open)) continue;
            if (open != null) closed.add(open);
            assertFalse(closed.contains(option.section),
                    "section reopened later in the list: " + option.section);
            open = option.section;
        }
    }

    @Test
    @DisplayName("a list option hands out a fresh copy of its default every time")
    void defaultList_isNotShared() {
        List<String> first = ConfigOption.BLOCK_BLACKLIST.defaultList();
        List<String> second = ConfigOption.BLOCK_BLACKLIST.defaultList();
        assertNotSame(first, second);
        first.add("minecraft:stone");
        assertFalse(ConfigOption.BLOCK_BLACKLIST.defaultList().contains("minecraft:stone"),
                "editing one copy must not change the declared default");
    }

    @Test
    @DisplayName("every list option offers an example entry for the generated file")
    void listOptions_haveAnExample() {
        for (ConfigOption option : ConfigOption.ALL) {
            if (option.kind != ConfigOption.Kind.STRING_LIST) continue;
            assertNotNull(option.listExample, option.path() + " needs an example entry");
            assertFalse(option.listExample.isBlank(), option.path() + " has a blank example");
        }
    }

    @Test
    @DisplayName("every option carries a comment, since both config files are edited by hand")
    void options_areDocumented() {
        for (ConfigOption option : ConfigOption.ALL) {
            assertNotNull(option.comment, option.path() + " has no comment");
            assertFalse(option.comment.isBlank(), option.path() + " has a blank comment");
        }
    }

    @Test
    @DisplayName("defaults match the behaviour the mod documents")
    void defaults_matchDocumentedBehaviour() {
        LootSettings d = LootSettings.defaults();
        assertTrue(d.enabled());
        assertTrue(d.mobDrops());
        assertTrue(d.blockDrops());
        assertTrue(d.netherBlocks());
        assertTrue(d.endBlocks());
        assertTrue(d.bossDrops());
        assertEquals(64, d.dragonEggStackSize());
        assertEquals(64, d.witherStarStackSize());
        assertEquals(64, d.wardenDiamondStackSize());
        assertEquals(64, d.elderGuardianSpongeStackSize());
        assertTrue(d.mobBlacklist().isEmpty(), "no mob is exempt out of the box");
        assertEquals(Set.of("minecraft:bedrock", "minecraft:barrier", "minecraft:command_block"),
                d.blockBlacklist());
        assertEquals(Set.of("minecraft:command_block", "minecraft:structure_block",
                "minecraft:command_block_minecart"), d.itemDropBlacklist());
        assertTrue(d.modBlacklist().isEmpty(), "no mod is excluded out of the box");
    }

    @Test
    @DisplayName("integer options are clamped to their declared range")
    void integers_areClamped() {
        // A hand-edited file can hold anything; both loaders must land on the same value.
        LootSettings low = ConfigOption.read(source(0));
        LootSettings high = ConfigOption.read(source(999));
        assertEquals(1, low.dragonEggStackSize());
        assertEquals(64, high.dragonEggStackSize());
    }

    private static ConfigOption.Source source(int everyInteger) {
        return new ConfigOption.Source() {
            @Override
            public boolean bool(ConfigOption option) {
                return (Boolean) option.defaultValue;
            }

            @Override
            public int integer(ConfigOption option) {
                return everyInteger;
            }

            @Override
            public Set<String> strings(ConfigOption option) {
                return Set.of();
            }
        };
    }
}
