package com.ma3auka.alaloot.loot;

import java.util.ArrayList;
import java.util.List;

import com.ma3auka.alaloot.AlaLoot;
import com.ma3auka.alaloot.core.LootConfig;
import com.ma3auka.alaloot.core.LootSettings;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The set of items a random drop can come from: every registered item, minus the two blacklists.
 *
 * <p>Built once and reused, because walking the item registry on every block break would be paid
 * for thousands of times a minute. It is rebuilt when {@link LootConfig#generation()} moves, which
 * is how a blacklist edit takes effect without anything having to remember to clear this cache.
 */
public final class ItemPool {

    private static final List<Item> POOL = new ArrayList<>();
    private static volatile int builtForGeneration = -1;

    private ItemPool() {}

    /** A random item from the pool, or an empty stack when every item has been filtered out. */
    public static ItemStack randomStack(RandomSource random) {
        List<Item> pool = pool();
        if (pool.isEmpty()) return ItemStack.EMPTY;
        return new ItemStack(pool.get(random.nextInt(pool.size())));
    }

    /** How many items can currently be rolled — what {@code /alaloot stats} reports. */
    public static int size() {
        return pool().size();
    }

    /**
     * Forces a rebuild on the next roll.
     *
     * <p>Needed on top of the generation check because the item registry itself changes: it is
     * frozen after mod loading and repopulated when a server starts, so a pool built during the
     * previous world holds {@link Item} instances that world no longer knows about.
     */
    public static synchronized void invalidate() {
        builtForGeneration = -1;
        POOL.clear();
    }

    private static List<Item> pool() {
        if (builtForGeneration != LootConfig.generation()) build();
        return POOL;
    }

    private static synchronized void build() {
        int generation = LootConfig.generation();
        if (builtForGeneration == generation) return;   // another thread got here first
        LootSettings settings = LootConfig.get();
        POOL.clear();
        int skipped = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            if (id != null
                    && (settings.itemDropBlacklist().contains(id.toString())
                    || settings.modBlacklist().contains(id.getNamespace()))) {
                skipped++;
                continue;
            }
            POOL.add(item);
        }
        builtForGeneration = generation;
        AlaLoot.LOGGER.info("AlaLoot pool built: {} items, {} skipped by blacklists", POOL.size(), skipped);
    }
}
