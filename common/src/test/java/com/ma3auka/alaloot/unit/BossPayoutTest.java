package com.ma3auka.alaloot.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ma3auka.alaloot.core.BossPayout;
import com.ma3auka.alaloot.core.LootSettings;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Unit tests for the fixed boss rewards.
 *
 * Why this matters:
 *   A boss kill is a once-per-world event for most players, so a wrong payout is the least likely
 *   bug to be caught by playing and the most annoying one to hit. Three switches stack here — the
 *   master switch, the boss-drops switch and the per-boss switch — and each of the four bosses
 *   reads its own stack size, which is exactly the shape where a copy-pasted branch pays the wrong
 *   boss the wrong amount.
 *
 *   Zero is load-bearing too: it means "treat this kill as an ordinary mob", so a boss whose payout
 *   is switched off still drops a random item rather than nothing at all.
 */
final class BossPayoutTest {

    @ParameterizedTest
    @EnumSource(BossPayout.Kind.class)
    @DisplayName("every boss pays a full stack with the defaults")
    void defaults_payFullStack(BossPayout.Kind kind) {
        assertEquals(64, BossPayout.stackSize(LootSettings.defaults(), kind));
    }

    @ParameterizedTest
    @EnumSource(BossPayout.Kind.class)
    @DisplayName("the master switch silences every boss")
    void masterSwitch_silencesAll(BossPayout.Kind kind) {
        assertEquals(0, BossPayout.stackSize(withSwitches(false, true, true), kind));
    }

    @ParameterizedTest
    @EnumSource(BossPayout.Kind.class)
    @DisplayName("the boss-drops switch silences every boss")
    void bossSwitch_silencesAll(BossPayout.Kind kind) {
        assertEquals(0, BossPayout.stackSize(withSwitches(true, false, true), kind));
    }

    @Test
    @DisplayName("each boss reads its own stack size, not a neighbour's")
    void stackSizes_arePerBoss() {
        LootSettings settings = withStackSizes(1, 2, 3, 4);
        assertEquals(1, BossPayout.stackSize(settings, BossPayout.Kind.ENDER_DRAGON));
        assertEquals(2, BossPayout.stackSize(settings, BossPayout.Kind.WITHER));
        assertEquals(3, BossPayout.stackSize(settings, BossPayout.Kind.WARDEN));
        assertEquals(4, BossPayout.stackSize(settings, BossPayout.Kind.ELDER_GUARDIAN));
    }

    @Test
    @DisplayName("switching off one boss leaves the other three paying")
    void perBossToggle_isScoped() {
        LootSettings settings = withPerBossFlags(false, true, true, true);
        assertEquals(0, BossPayout.stackSize(settings, BossPayout.Kind.ENDER_DRAGON));
        assertEquals(64, BossPayout.stackSize(settings, BossPayout.Kind.WITHER));
        assertEquals(64, BossPayout.stackSize(settings, BossPayout.Kind.WARDEN));
        assertEquals(64, BossPayout.stackSize(settings, BossPayout.Kind.ELDER_GUARDIAN));
    }

    // ------------------------------------------------------------- factories

    private static LootSettings withSwitches(boolean enabled, boolean bossDrops, boolean perBoss) {
        LootSettings d = LootSettings.defaults();
        return new LootSettings(enabled, d.mobDrops(), d.blockDrops(), d.netherBlocks(), d.endBlocks(),
                bossDrops, d.dragonEggStackSize(), d.witherStarStackSize(), d.wardenDiamondStackSize(),
                d.elderGuardianSpongeStackSize(), perBoss, perBoss, perBoss, perBoss,
                d.mobBlacklist(), d.blockBlacklist(), d.itemDropBlacklist(), d.modBlacklist());
    }

    private static LootSettings withStackSizes(int dragon, int wither, int warden, int guardian) {
        LootSettings d = LootSettings.defaults();
        return new LootSettings(d.enabled(), d.mobDrops(), d.blockDrops(), d.netherBlocks(), d.endBlocks(),
                d.bossDrops(), dragon, wither, warden, guardian,
                d.dragonDrop(), d.witherDrop(), d.wardenDrop(), d.elderGuardianDrop(),
                d.mobBlacklist(), d.blockBlacklist(), d.itemDropBlacklist(), d.modBlacklist());
    }

    private static LootSettings withPerBossFlags(boolean dragon, boolean wither,
                                                 boolean warden, boolean guardian) {
        LootSettings d = LootSettings.defaults();
        return new LootSettings(d.enabled(), d.mobDrops(), d.blockDrops(), d.netherBlocks(), d.endBlocks(),
                d.bossDrops(), d.dragonEggStackSize(), d.witherStarStackSize(),
                d.wardenDiamondStackSize(), d.elderGuardianSpongeStackSize(),
                dragon, wither, warden, guardian,
                d.mobBlacklist(), d.blockBlacklist(), d.itemDropBlacklist(), d.modBlacklist());
    }
}
