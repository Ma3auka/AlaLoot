# Testing — AlaLoot

This document tracks what is covered by automated tests in this mod and **why** each test exists. It is the answer to *"what bug class does this catch?"* — not a vanity counter of test cases.

For studio-level testing strategy and rationale, see `_docs/14_TESTING_STRATEGY.md` in the workspace.

---

## Quick reference

| Tier | Tool | Run with |
|---|---|---|
| 1 — Unit | JUnit 5 | `./gradlew test` |
| 2 — GameTest | NeoForge `@GameTest` | `./gradlew runGameTestServer` (Phase 2) |

---

## Tier 1 — Unit tests

**Location:** `src/test/java/com/ma3auka/alaloot/unit/`
**Status:** ✅ Phase 1 implemented — all 13 cases passing (`./gradlew test`)
**Cases:** 13 (1 parameterized × 11 inputs + 2 standalone)

### `DropChanceTest` — drop-chance curve (`com.ma3auka.alaloot.util.DropChance`)

The chance formula `min(xpLevel, 100) / 100` is the user-facing contract of the mod. Bugs here are silent — players just see "wrong" drop rates without crashes.

| # | Test | Bug class caught |
|---|---|---|
| 1 | `forLevel_followsContract[xpLevel=0 → chance=0.0]` | Boundary: zero XP must yield zero |
| 2 | `forLevel_followsContract[xpLevel=-1 → chance=0.0]` | Negative XP safety |
| 3 | `forLevel_followsContract[xpLevel=-100 → chance=0.0]` | Deep negative safety |
| 4 | `forLevel_followsContract[xpLevel=1 → chance=0.01]` | Linear region: 1% per level |
| 5 | `forLevel_followsContract[xpLevel=10 → chance=0.10]` | Linear region: round numbers |
| 6 | `forLevel_followsContract[xpLevel=50 → chance=0.50]` | Linear region: midpoint |
| 7 | `forLevel_followsContract[xpLevel=99 → chance=0.99]` | Off-by-one: just below cap |
| 8 | `forLevel_followsContract[xpLevel=100 → chance=1.0]` | Cap boundary: exact value |
| 9 | `forLevel_followsContract[xpLevel=101 → chance=1.0]` | Off-by-one: just above cap |
| 10 | `forLevel_followsContract[xpLevel=1000 → chance=1.0]` | Saturation: large XP |
| 11 | `forLevel_followsContract[xpLevel=Integer.MAX_VALUE → chance=1.0]` | Integer overflow guard |
| 12 | `forLevel_isDeterministic` | Catches accidental randomness in formula |
| 13 | `forLevel_stayInValidRange` | NaN / out-of-[0,1] regression net |

**Real bug this catches:** if someone refactors `Math.min(xpLevel, 100) / 100.0` into integer division (`/ 100` without the `.0`), all chances below xp=100 become exactly 0 — the mod silently stops dropping anything. Test #4 catches this on the next build.

---

## Tier 2 — NeoForge GameTests

**Location:** `src/main/java/com/ma3auka/alaloot/gametest/` (to be created)
**Status:** 🟡 Phase 2 — not implemented yet

### Planned scenarios (priority order)

1. **`bossSkippedByMobHandler`** — kill a Wither, original Nether Star drop preserved (this was a real regression class earlier, see `BossLootEventHandler`).
2. **`mobDropsLootWhenPlayerHasXp`** — kill a Zombie with player at xpLevel=100, exactly one ItemEntity present in drops.
3. **`mobDropsNothingWithZeroXp`** — kill a Zombie with player at xpLevel=0, no ItemEntity from AlaLoot logic.
4. **`blacklistedMobSkipped`** — kill a mob from `MOB_BLACKLIST`, vanilla drop preserved.
5. **`blockDropsLootWithXp`** — break a stone block with xpLevel=100, ItemEntity present.
6. **`netherBlockDropsRespectFlag`** — break a Netherrack with `ENABLE_NETHER_BLOCKS=false`, vanilla drop preserved.

**Why deferred:** GameTest API on NeoForge 26.1 needs first-run verification before we commit to specific imports / helper signatures. See `_docs/14_TESTING_STRATEGY.md` §5.

---

## Coverage map (what is and isn't tested)

| Production class / method | Tier 1 | Tier 2 | Why not / Notes |
|---|---|---|---|
| `DropChance.forLevel(int)` (util) | ✅ 100% | — | Pure math in MC-free helper class, fully covered. |
| `MobLootEventHandler.currentChance(Player)` | ⚪ | 🟡 planned | Thin Player wrapper around `DropChance.forLevel`. |
| `MobLootEventHandler.rollChance(Level, Player)` | ⚪ | 🟡 planned | Probabilistic by design; GameTest checks behaviour over time. |
| `MobLootEventHandler.onLivingDrops(LivingDropsEvent)` | ❌ | 🟡 planned | Event handler — only testable in-game. |
| `BlockLootEventHandler.onBlockDrops` | ❌ | 🟡 planned | Same. |
| `BossLootEventHandler.tryHandle` | ❌ | 🟡 planned | High priority for Tier 2 (history of regressions). |
| `RandomItemHelper.randomStack` | ❌ | 🟡 planned | Reads BuiltInRegistries — needs MC bootstrap. |
| `RandomItemHelper.poolSize` / `invalidate` | ❌ | ❌ | Pool size depends on MC version — flaky to assert. |
| `BlockCategoryHelper.classify(BlockState)` | ❌ | 🟡 planned | Could be partially refactored to test path-string logic separately (future work). |
| `AlaLootConfig.SPEC` | ❌ | ❌ | NeoForge handles config parsing; not our code. |
| `AlaLootCommand` | ❌ | 🟡 planned | Commands testable only in-game. |
| `AlaLootClient` (rendering) | ❌ | ❌ | Out of scope — no visual regression testing. |

---

## Adding a new test

1. Find / extract the pure logic. If a method takes MC types, look for math/branching that could move into a primitive-arg helper.
2. Add the test under `src/test/java/com/ma3auka/alaloot/unit/<Name>Test.java`.
3. Open the test class with a `Why this matters:` javadoc block — what bug class does it catch?
4. Run `./gradlew test` and confirm green.
5. Add a row to the table above with the exact bug class.

If the bug class can only be expressed as in-game behaviour, defer to Tier 2 (Phase 2 backlog).

---

*Last updated: 2026-04-26 — Phase 1 (JUnit) complete, Phase 2 (GameTest) deferred.*
