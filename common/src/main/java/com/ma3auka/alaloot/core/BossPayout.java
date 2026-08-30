package com.ma3auka.alaloot.core;

/**
 * The four bosses that pay a fixed legendary stack instead of rolling the random table, and how
 * large that stack is.
 *
 * <p>No Minecraft imports: mapping a real entity to a {@link Kind}, and a {@link Kind} to an actual
 * item, belongs to {@code com.ma3auka.alaloot.loot.BossLoot}. What is decided here is the part with
 * branches worth testing — the master switch, the per-boss switch and the configured stack size.
 */
public final class BossPayout {

    public enum Kind { ENDER_DRAGON, WITHER, WARDEN, ELDER_GUARDIAN }

    private BossPayout() {}

    /**
     * How many items this boss pays out, or {@code 0} when it pays nothing.
     *
     * <p>Zero also means "fall through to the ordinary mob rules": a Wither killed while
     * {@code enableWitherDrop} is off is treated like any other mob, which is the behaviour the
     * NeoForge-only versions had and the one an operator toggling a single boss expects.
     */
    public static int stackSize(LootSettings settings, Kind kind) {
        if (!settings.enabled()) return 0;
        if (!settings.bossDrops()) return 0;
        return switch (kind) {
            case ENDER_DRAGON -> settings.dragonDrop() ? settings.dragonEggStackSize() : 0;
            case WITHER -> settings.witherDrop() ? settings.witherStarStackSize() : 0;
            case WARDEN -> settings.wardenDrop() ? settings.wardenDiamondStackSize() : 0;
            case ELDER_GUARDIAN -> settings.elderGuardianDrop() ? settings.elderGuardianSpongeStackSize() : 0;
        };
    }
}
