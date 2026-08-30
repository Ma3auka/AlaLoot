package com.ma3auka.alaloot.core;

/**
 * Live settings, shared by every handler and by the {@code /alaloot} command.
 *
 * <p>Handlers read {@link #get()} on the hot path — it returns an already-built immutable record, so
 * breaking a block never touches the loader's config machinery. The loader supplies a
 * {@link Backend} at startup; from then on the mod neither knows nor cares whether the values came
 * from a NeoForge {@code ModConfigSpec} or a Fabric JSON file.
 *
 * <p>{@link #generation()} counts reloads. The item pool is filtered by the two blacklists, so it
 * remembers the generation it was built under and rebuilds itself when that number moves. Pulling
 * rather than pushing is deliberate: a cache that has to be told about a reload is a cache someone
 * eventually forgets to tell, and the symptom — a banned item still dropping — reads as "the
 * blacklist does nothing" rather than as a stale cache.
 */
public final class LootConfig {

    /** Storage, implemented once per loader. */
    public interface Backend {
        /** Reads current values. Called on bind, on reload, and after every {@link #set}. */
        LootSettings load();

        /** Updates one value in memory. */
        void set(ConfigOption option, Object value);

        /** Flushes in-memory values to disk, so an in-game change survives a restart. */
        void save();
    }

    private static volatile LootSettings current = LootSettings.defaults();
    private static volatile int generation = 1;
    private static volatile Backend backend;

    private LootConfig() {}

    /** Called once per loader during mod construction. */
    public static void bind(Backend newBackend) {
        backend = newBackend;
        reload();
    }

    public static LootSettings get() {
        return current;
    }

    /** Bumped on every reload. Caches derived from the config compare against this. */
    public static int generation() {
        return generation;
    }

    /** Re-reads values from the backend and bumps the generation. */
    public static void reload() {
        Backend b = backend;
        LootSettings loaded = b == null ? LootSettings.defaults() : b.load();
        current = loaded == null ? LootSettings.defaults() : loaded;
        generation++;
    }

    /**
     * Changes one option, writes it to disk and refreshes the live values — the path used by
     * {@code /alaloot toggle} and {@code /alaloot blacklist}. Persisting here rather than in the
     * command is what keeps an in-game change from being lost on the next world load.
     */
    public static void set(ConfigOption option, Object value) {
        Backend b = backend;
        if (b == null) return;
        b.set(option, value);
        b.save();
        reload();
    }

    /** Test hook: drop the backend and return to declared defaults. */
    public static void resetForTesting() {
        backend = null;
        current = LootSettings.defaults();
        generation++;
    }
}
