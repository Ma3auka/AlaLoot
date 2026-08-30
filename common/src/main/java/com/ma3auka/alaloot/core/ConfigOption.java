package com.ma3auka.alaloot.core;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The single declaration of every config entry: its section, key, type, default and valid range.
 *
 * <p>Both loaders build their storage from this list — the NeoForge backend turns it into a
 * {@code ModConfigSpec} so the existing {@code alaloot-server.toml} and the in-game Settings screen
 * keep working, the Fabric backend reads and writes the same sections and keys as JSON. Adding an
 * option therefore means editing this file and {@link LootSettings}, and both loaders pick it up;
 * there is no third place to forget.
 *
 * <p>Sections and key names are exactly the ones the NeoForge-only versions used, so a player
 * upgrading from 1.3.x keeps their settings instead of silently reverting to the defaults.
 */
public final class ConfigOption {

    public enum Kind { BOOL, INT, STRING_LIST }

    // ---------------------------------------------------------------- [general]

    public static final ConfigOption ENABLED = bool("general", "enabled", true,
            "Enable the AlaLoot mod globally");

    // ------------------------------------------------------------------- [mobs]

    public static final ConfigOption ENABLE_MOB_DROP = bool("mobs", "enableMobDrop", true,
            "Replace mob loot with a random item. Drop chance equals the killer XP level, capped at 100");

    // ----------------------------------------------------------------- [blocks]

    public static final ConfigOption ENABLE_BLOCK_DROP = bool("blocks", "enableBlockDrop", true,
            "Replace block drops with a random item. Drop chance equals the breaker XP level, capped at 100");
    public static final ConfigOption ENABLE_NETHER_BLOCKS = bool("blocks", "enableNetherBlocks", true,
            "Include Nether blocks (netherrack, basalt, soul sand, crimson and warped wood ...)");
    public static final ConfigOption ENABLE_END_BLOCKS = bool("blocks", "enableEndBlocks", true,
            "Include End blocks (end stone, purpur, chorus, shulker boxes ...)");

    // ----------------------------------------------------------------- [bosses]

    public static final ConfigOption ENABLE_BOSS_DROPS = bool("bosses", "enableBossDrops", true,
            "Bosses pay out a fixed legendary stack instead of rolling the random table");
    public static final ConfigOption DRAGON_EGG_STACK_SIZE = integer("bosses", "dragonEggStackSize", 64, 1, 64,
            "Dragon eggs dropped by the Ender Dragon");
    public static final ConfigOption WITHER_STAR_STACK_SIZE = integer("bosses", "witherStarStackSize", 64, 1, 64,
            "Nether stars dropped by the Wither");
    public static final ConfigOption WARDEN_DIAMOND_STACK_SIZE = integer("bosses", "wardenDiamondStackSize", 64, 1, 64,
            "Diamonds dropped by the Warden");
    public static final ConfigOption ELDER_GUARDIAN_SPONGE_STACK_SIZE =
            integer("bosses", "elderGuardianSpongeStackSize", 64, 1, 64,
                    "Sponges dropped by an Elder Guardian");
    public static final ConfigOption ENABLE_DRAGON_DROP = bool("bosses", "enableDragonDrop", true,
            "Ender Dragon pays out");
    public static final ConfigOption ENABLE_WITHER_DROP = bool("bosses", "enableWitherDrop", true,
            "Wither pays out");
    public static final ConfigOption ENABLE_WARDEN_DROP = bool("bosses", "enableWardenDrop", true,
            "Warden pays out");
    public static final ConfigOption ENABLE_ELDER_GUARDIAN_DROP = bool("bosses", "enableElderGuardianDrop", true,
            "Elder Guardian pays out");

    // -------------------------------------------------------------- [blacklist]

    public static final ConfigOption MOB_BLACKLIST = stringList("blacklist", "mobBlacklist",
            "Mobs that keep their vanilla loot, by entity id",
            "minecraft:bat");
    public static final ConfigOption BLOCK_BLACKLIST = stringList("blacklist", "blockBlacklist",
            "Blocks that keep their vanilla drops, by block id",
            "minecraft:bedrock",
            "minecraft:bedrock", "minecraft:barrier", "minecraft:command_block");
    public static final ConfigOption ITEM_DROP_BLACKLIST = stringList("blacklist", "itemDropBlacklist",
            "Items that never appear as a random drop, by item id",
            "minecraft:command_block",
            "minecraft:command_block", "minecraft:structure_block", "minecraft:command_block_minecart");
    public static final ConfigOption MOD_BLACKLIST = stringList("blacklist", "modBlacklist",
            "Whole mods to exclude from random drops, by mod id",
            "examplemod");

    /** Every option, in file order. Backends iterate this to build their storage. */
    public static final List<ConfigOption> ALL = List.of(
            ENABLED,
            ENABLE_MOB_DROP,
            ENABLE_BLOCK_DROP, ENABLE_NETHER_BLOCKS, ENABLE_END_BLOCKS,
            ENABLE_BOSS_DROPS,
            DRAGON_EGG_STACK_SIZE, WITHER_STAR_STACK_SIZE,
            WARDEN_DIAMOND_STACK_SIZE, ELDER_GUARDIAN_SPONGE_STACK_SIZE,
            ENABLE_DRAGON_DROP, ENABLE_WITHER_DROP, ENABLE_WARDEN_DROP, ENABLE_ELDER_GUARDIAN_DROP,
            MOB_BLACKLIST, BLOCK_BLACKLIST, ITEM_DROP_BLACKLIST, MOD_BLACKLIST);

    /**
     * How a backend hands values back. Implementations return the stored value; clamping to the
     * declared range is done here so a hand-edited file behaves the same on both loaders.
     */
    public interface Source {
        boolean bool(ConfigOption option);

        int integer(ConfigOption option);

        Set<String> strings(ConfigOption option);
    }

    /** Assembles a settings record from a backend. The one place field order is decided. */
    public static LootSettings read(Source src) {
        return new LootSettings(
                src.bool(ENABLED),
                src.bool(ENABLE_MOB_DROP),
                src.bool(ENABLE_BLOCK_DROP),
                src.bool(ENABLE_NETHER_BLOCKS),
                src.bool(ENABLE_END_BLOCKS),
                src.bool(ENABLE_BOSS_DROPS),
                clamp(src.integer(DRAGON_EGG_STACK_SIZE), DRAGON_EGG_STACK_SIZE),
                clamp(src.integer(WITHER_STAR_STACK_SIZE), WITHER_STAR_STACK_SIZE),
                clamp(src.integer(WARDEN_DIAMOND_STACK_SIZE), WARDEN_DIAMOND_STACK_SIZE),
                clamp(src.integer(ELDER_GUARDIAN_SPONGE_STACK_SIZE), ELDER_GUARDIAN_SPONGE_STACK_SIZE),
                src.bool(ENABLE_DRAGON_DROP),
                src.bool(ENABLE_WITHER_DROP),
                src.bool(ENABLE_WARDEN_DROP),
                src.bool(ENABLE_ELDER_GUARDIAN_DROP),
                src.strings(MOB_BLACKLIST),
                src.strings(BLOCK_BLACKLIST),
                src.strings(ITEM_DROP_BLACKLIST),
                src.strings(MOD_BLACKLIST));
    }

    /** Settings built purely from the declared defaults — used before any file is read. */
    public static LootSettings defaults() {
        return read(DEFAULTS);
    }

    private static final Source DEFAULTS = new Source() {
        @Override
        public boolean bool(ConfigOption o) {
            return (Boolean) o.defaultValue;
        }

        @Override
        public int integer(ConfigOption o) {
            return (Integer) o.defaultValue;
        }

        @Override
        public Set<String> strings(ConfigOption o) {
            return new LinkedHashSet<>(o.defaultList());
        }
    };

    private static int clamp(int value, ConfigOption o) {
        if (value < o.min) return (int) o.min;
        if (value > o.max) return (int) o.max;
        return value;
    }

    // ---------------------------------------------------------------- instance

    public final String section;
    public final String key;
    public final Kind kind;
    public final Object defaultValue;
    public final double min;
    public final double max;
    public final String comment;
    /** Sample entry a list option shows in the generated file, so the format is obvious. */
    public final String listExample;

    private ConfigOption(String section, String key, Kind kind, Object defaultValue,
                         double min, double max, String comment, String listExample) {
        this.section = section;
        this.key = key;
        this.kind = kind;
        this.defaultValue = defaultValue;
        this.min = min;
        this.max = max;
        this.comment = comment;
        this.listExample = listExample;
    }

    /** {@code general.enabled} — the flat path used in log messages and command feedback. */
    public String path() {
        return section + "." + key;
    }

    /**
     * The declared default of a list option, as a fresh mutable copy.
     *
     * <p>Returned as a copy on purpose: {@code /alaloot blacklist add} edits the list it is handed,
     * and handing out the shared default would let one command permanently rewrite what "default"
     * means for the rest of the run.
     */
    @SuppressWarnings("unchecked")
    public List<String> defaultList() {
        return kind == Kind.STRING_LIST
                ? new ArrayList<>((List<String>) defaultValue)
                : new ArrayList<>();
    }

    private static ConfigOption bool(String section, String key, boolean def, String comment) {
        return new ConfigOption(section, key, Kind.BOOL, def, 0, 0, comment, null);
    }

    private static ConfigOption integer(String section, String key, int def, int min, int max, String comment) {
        return new ConfigOption(section, key, Kind.INT, def, min, max, comment, null);
    }

    private static ConfigOption stringList(String section, String key, String comment,
                                           String example, String... defaults) {
        return new ConfigOption(section, key, Kind.STRING_LIST, List.of(defaults), 0, 0, comment, example);
    }
}
