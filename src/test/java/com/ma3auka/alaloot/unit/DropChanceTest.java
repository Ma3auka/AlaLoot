package com.ma3auka.alaloot.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ma3auka.alaloot.util.DropChance;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pure-math unit tests for the drop-chance curve.
 *
 * Why this matters:
 *   The chance formula `min(xpLevel, 100) / 100` is the user-facing contract
 *   of the mod ("level 50 = 50% drop chance"). Off-by-one errors at the cap
 *   boundary (xp=100), unsafe handling of negative XP, or accidental cast
 *   changes (int division vs double) would all silently break gameplay
 *   without crashing. Asserting the curve point-by-point catches every one
 *   of these regressions before a build leaves the dev machine.
 */
final class DropChanceTest {

    private static final double EPSILON = 1.0e-9;

    @ParameterizedTest(name = "xpLevel={0} → chance={1}")
    @CsvSource({
            // boundary: zero / negative XP must always yield 0.0 (no drop)
            "0,    0.0",
            "-1,   0.0",
            "-100, 0.0",

            // linear region: 1% per level
            "1,   0.01",
            "10,  0.10",
            "50,  0.50",
            "99,  0.99",

            // cap boundary: exactly 100 must reach 1.0
            "100, 1.0",

            // saturation: anything above the cap is clamped to 1.0
            "101,        1.0",
            "1000,       1.0",
            "2147483647, 1.0"  // Integer.MAX_VALUE — guards against overflow
    })
    @DisplayName("forLevel maps XP to the documented 0-100% curve")
    void forLevel_followsContract(int xpLevel, double expected) {
        assertEquals(expected, DropChance.forLevel(xpLevel), EPSILON);
    }

    @Test
    @DisplayName("forLevel is deterministic — same input, same output")
    void forLevel_isDeterministic() {
        for (int i = 0; i < 100; i++) {
            assertEquals(0.5, DropChance.forLevel(50), EPSILON);
        }
    }

    @Test
    @DisplayName("forLevel never returns NaN or values outside [0, 1]")
    void forLevel_stayInValidRange() {
        int[] samples = {Integer.MIN_VALUE, -1, 0, 1, 50, 100, 101, Integer.MAX_VALUE};
        for (int xp : samples) {
            double c = DropChance.forLevel(xp);
            assertFalse(Double.isNaN(c), "NaN at xp=" + xp);
            assertTrue(c >= 0.0 && c <= 1.0, "Out-of-range chance " + c + " at xp=" + xp);
        }
    }
}
