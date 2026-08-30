package com.ma3auka.alaloot.core;

/**
 * What kind of block was broken.
 *
 * <p>Kept free of Minecraft imports so the eligibility rules that read it stay unit-testable —
 * classifying a real {@code BlockState} into one of these is the job of
 * {@code com.ma3auka.alaloot.util.BlockCategoryHelper}.
 *
 * <p>Only {@link #NETHER} and {@link #END} change behaviour today; the rest exist because
 * {@code /alaloot info} reports the category of the block a player is looking at, and because the
 * two dimension toggles are only meaningful next to the categories they do not cover.
 */
public enum BlockCategory {
    EARTH_STONE,
    ORE,
    WOOD_NATURE,
    BUILDING,
    NETHER,
    END
}
