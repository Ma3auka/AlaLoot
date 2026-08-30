package com.ma3auka.alaloot.util;

/**
 * Pure-math drop-chance curve, deliberately kept free of any Minecraft imports
 * so JUnit tests can load it without a full MC runtime on the test classpath.
 *
 * The curve: each XP level adds 1% drop chance, capped at 100% from level 100
 * onwards. Negative or zero XP levels yield zero chance.
 */
public final class DropChance {
    private DropChance() {}

    public static double forLevel(int xpLevel) {
        if (xpLevel <= 0) return 0.0;
        return Math.min(xpLevel, 100) / 100.0;
    }
}
