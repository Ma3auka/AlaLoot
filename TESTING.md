# Testing — Ala Loot

This document tracks what is covered by automated tests in this mod and **why** each test exists. It is the answer to *"what bug class does this catch?"* — not a vanity counter of test cases.

For studio-level testing strategy and rationale, see `_docs/14_TESTING_STRATEGY.md` in the workspace.

---

## Quick reference

| Tier | Tool | Run with |
|---|---|---|
| 1 — Unit | JUnit 5 | `./gradlew :common:test` (also part of `./gradlew build`) |
| 2 — GameTest | Loader game tests, bodies shared | not implemented yet — see below |

---

## What multiloader changed

Since 1.4.0 the mod ships on two loaders from one code base, and that moved where the risk is. The
gameplay decisions live in `common/`, so they can be tested once; what each loader adds is the
*route* into those decisions — NeoForge through `LivingDropsEvent` / `BlockDropsEvent`, Fabric
through mixins on `LivingEntity.dropAllDeathLoot` and `Block.dropResources`.

That makes two distinct failure classes:

1. **The shared rule is wrong** — both jars are wrong in the same way. Tier 1 catches this.
2. **A loader's route is wrong** — one jar behaves differently, and nothing crashes. Unit tests
   cannot see this at all: a mixin that fails to find its target only reports at game load, and a
   mixin that finds the wrong target reports nothing whatsoever. This is Tier 2 territory, and
   until it exists the check is manual (`./gradlew :fabric:runClient` / `:neoforge:runClient`).

---

## Tier 1 — Unit tests

**Location:** `common/src/test/java/com/ma3auka/alaloot/unit/`
**Status:** ✅ 47 cases passing (`./gradlew :common:test`)

| Class | Cases | What it pins down |
|---|---|---|
| `DropChanceTest` | 13 | The `min(xpLevel, 100) / 100` curve — the user-facing contract of the mod |
| `LootEligibilityTest` | 13 | Whether Ala Loot takes a drop over at all: master switch, per-group toggles, three blacklists, dimension gates |
| `BossPayoutTest` | 14 | The fixed boss rewards: three stacked switches and four independent stack sizes |
| `ConfigOptionTest` | 7 | The shared config declaration itself: no duplicate paths, contiguous sections, list defaults handed out as copies, documented defaults, range clamping |

### `DropChanceTest` — drop-chance curve (`util.DropChance`)

**Real bug this catches:** if someone refactors `Math.min(xpLevel, 100) / 100.0` into integer
division (`/ 100` without the `.0`), every chance below xp=100 becomes exactly 0 — the mod silently
stops dropping anything, with no crash and no log line.

### `LootEligibilityTest` — the take-over decision (`core.LootEligibility`)

**Real bug this catches:** the rule that decides whether to replace a drop is the one place the two
loaders can silently disagree. If it lived in the adapters, a fix applied to the NeoForge event
handler would leave the Fabric mixin behaving differently for months — the mod would look "buggy on
Fabric" with nothing to point at. Pinning the truth table here makes "same mod on both loaders" a
checked claim.

Also covers the case that reads as "the blacklist does nothing": ids compared in the wrong form, and
`modBlacklist` matched against a namespace that was parsed incorrectly.

### `BossPayoutTest` — fixed boss rewards (`core.BossPayout`)

**Real bug this catches:** a boss kill is a once-per-world event for most players, so a wrong payout
is the least likely bug to be found by playing. Three switches stack (master, boss-drops, per-boss)
and each boss reads its own stack size — exactly the shape where a copy-pasted branch pays the wrong
boss the wrong amount. The tests also pin that a switched-off boss falls through to the ordinary mob
rules rather than dropping nothing.

### `ConfigOptionTest` — the shared config declaration (`core.ConfigOption`)

**Real bug this catches:** both loaders build their storage by walking `ConfigOption.ALL`, so a
mistake here is a mistake in both jars at once, and none of it is visible to the compiler. An option
declared but left out of `ALL` never appears in either config file. A section that reappears later
in the list gets opened twice by the NeoForge backend, nesting the second group of keys inside a
section of the same name. A list default handed out by reference lets a single
`/alaloot blacklist add` rewrite what "default" means for the rest of the run.

---

## Tier 2 — GameTests

**Status:** 🟡 not implemented. AlaAggro has this working on both loaders (11 scenarios, shared
bodies, `common/src/gametest/`) — that is the template to copy, including its notes about needing a
custom `GameTestInstance` and a separate mod id for the game-test source set.

### Planned scenarios (priority order)

The first two exist because of the failure class multiloader introduced: they must run on **both**
loaders, and disagreement between them is the finding.

1. **`mobLootReplacedOnBothLoaders`** — kill a zombie with the player at xpLevel=100; exactly one item entity, and it is not zombie flesh.
2. **`blockDropReplacedOnBothLoaders`** — break stone at xpLevel=100; the cobblestone is gone and one random item is present.
3. **`killExperienceStillDrops`** — the Fabric mixin cancels `dropAllDeathLoot` and has to re-issue `dropExperience` by hand; if that call is lost, mobs stop giving XP on Fabric only, which also freezes the drop chance since the chance *is* the XP level.
4. **`oreExperienceStillDrops`** — same shape for blocks: the Fabric mixin has to call `spawnAfterBreak`, or mining diamond ore stops giving experience on Fabric only.
5. **`bossPaysFixedStack`** — kill a Wither, get exactly the configured nether-star stack.
6. **`blacklistedMobKeepsVanillaLoot`** — a mob in `mobBlacklist` drops its vanilla loot untouched.
7. **`netherBlockRespectsDimensionGate`** — break netherrack with `enableNetherBlocks=false`, vanilla drop preserved.

Scenarios 3 and 4 are the ones worth writing first: they are the two places where the Fabric route
has to reproduce behaviour the NeoForge events get for free, and both fail silently.

---

## Coverage map (what is and isn't tested)

| Production class | Tier 1 | Tier 2 | Notes |
|---|---|---|---|
| `util.DropChance` | ✅ | — | Pure math, fully covered |
| `core.LootEligibility` | ✅ | — | Pure branching, fully covered |
| `core.BossPayout` | ✅ | — | Pure branching, fully covered |
| `core.ConfigOption` / `core.LootSettings` | ✅ | — | Declaration and defaults covered; the two backends are not |
| `core.LootConfig` | ⚪ | 🟡 planned | Generation counter and reload path; needs a fake backend to be worth testing |
| `loot.LootRules` | ❌ | 🟡 planned | Needs a live `Level` and `Player` — the decisions inside it are covered by `LootEligibility` / `BossPayout` |
| `loot.BossLoot` | ❌ | 🟡 planned | Maps entity classes to `BossPayout.Kind`; only meaningful against real entities |
| `loot.ItemPool` | ❌ | 🟡 planned | Walks `BuiltInRegistries` — needs an MC bootstrap. Pool size varies by version, so assert filtering, never a count |
| `util.BlockCategoryHelper` | ❌ | 🟡 planned | Reads block tags; the categories it returns are covered indirectly through `LootEligibility` |
| `command.AlaLootCommand` | ❌ | 🟡 planned | Brigadier tree — testable only in-game |
| `fabric.mixin.*` | ❌ | 🟡 **highest value** | The whole point of Tier 2 here: a mixin that misses its target is silent |
| `fabric.FabricConfigBackend` | ❌ | ❌ | File I/O; would need a temp-dir harness |
| `neoforge.NeoForgeConfigBackend` | ❌ | ❌ | Builds a `ModConfigSpec`; NeoForge owns the parsing |
| `neoforge.AlaLootNeoForgeClient` | ❌ | ❌ | Out of scope — no visual regression testing |

---

## Adding a new test

1. Find / extract the pure logic. If a method takes MC types, look for math or branching that could move into a primitive-arg helper in `core/` or `util/`.
2. Add the test under `common/src/test/java/com/ma3auka/alaloot/unit/<Name>Test.java`.
3. Open the test class with a `Why this matters:` javadoc block — what bug class does it catch?
4. Run `./gradlew :common:test` and confirm green.
5. Add a row to the table above with the exact bug class.

Architectural constraint worth repeating: testable logic must live in a file with **no Minecraft
imports**. A package-private method inside an MC-importing class does not work — the JVM fails with
`NoClassDefFoundError` while loading the test class. That is why `core/` holds the decisions and
`loot/` holds the parts that touch the game.

If the bug class can only be expressed as in-game behaviour, put it in the Tier 2 list above rather
than writing a unit test that asserts nothing real.

---

*Last updated: 2026-08-30 — Tier 1 grown to 47 cases for the multiloader split; Tier 2 still open, with the two Fabric-route scenarios as the first thing to write.*
