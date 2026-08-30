package com.ma3auka.alaloot;

import org.slf4j.Logger;

import com.ma3auka.alaloot.core.LootConfig;
import com.ma3auka.alaloot.loot.ItemPool;
import com.mojang.logging.LogUtils;

/**
 * Shared entry point. Each loader constructs its own config backend and calls {@link #init}; from
 * there on the mod behaves identically on both, because everything past this line is common code.
 */
public final class AlaLoot {

    public static final String MODID = "alaloot";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static volatile String version = "?";

    private AlaLoot() {}

    /**
     * @param backend      loader-specific config storage
     * @param modVersion   version string as the loader reports it, for the startup line
     */
    public static void init(LootConfig.Backend backend, String modVersion) {
        version = modVersion;
        LootConfig.bind(backend);
        LOGGER.info("Ala Loot {} initialised", modVersion);
    }

    public static String version() {
        return version;
    }

    /**
     * Called by both loaders when a server starts.
     *
     * <p>The item pool has to be dropped here rather than only on a config change: the item
     * registry is repopulated per server, so a pool built during the previous world holds items
     * that world no longer knows about.
     */
    public static void onServerStarting() {
        ItemPool.invalidate();
        LOGGER.info("Ala Loot: server starting, item pool will be rebuilt");
    }
}
