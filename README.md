# Ala Loot

A Minecraft mod that replaces vanilla loot with random items from the full item registry. The drop chance equals your XP level — at level 100 every block break and every mob kill gives you something. Boss kills always reward fixed legendary stacks.

- **Minecraft:** 26.2
- **Loaders:** NeoForge 26.2.0.67 and Fabric (Loader 0.19.3, Fabric API 0.153.0+26.2)
- **Java:** 25
- **Side:** server-side only — vanilla clients can join servers running Ala Loot
- **License:** MIT
- **Languages:** English, Русский, Українська, 简体中文, Deutsch, Español, Français, Português (BR)

## How it works

| Action | Effect |
|---|---|
| Player breaks a block | Vanilla drop is replaced by a random item; chance = `min(player.xpLevel, 100) / 100`. +1 XP granted regardless of the roll. |
| Player kills a mob | Same chance formula. +30 XP granted regardless of the roll. A failed roll has a 5% chance of dropping a nearly broken tool instead. |
| Boss kill (Ender Dragon, Wither, Warden, Elder Guardian) | Fixed legendary stack — always drops. |

A losing roll costs you the vanilla drop: that is the point of the roulette. Blocks are sorted into six categories, and the Nether and End ones can be switched off separately so those dimensions keep vanilla drops.

## Commands

`reload`, `toggle` and `blacklist` require operator permission (`COMMANDS_GAMEMASTER`); `stats` and `info` are open to everyone.

```
/alaloot reload          Reload the server config without a restart.
/alaloot stats           Show your current drop chance and the item-pool size.
/alaloot info            Show the Ala Loot category of the block you are looking at.
/alaloot toggle <mob|block|boss>                  Toggle that group of drops.
/alaloot blacklist <add|remove> <mob|block|item|mod> <id>   Manage a blacklist live.
```

Changes made with `toggle` and `blacklist` are written to the config file, so they survive a restart.

## Configuration

| Loader | File |
|---|---|
| NeoForge | `config/alaloot-server.toml` |
| Fabric | `config/alaloot.json` |

Both files carry the same sections and keys — `general`, `mobs`, `blocks`, `bosses`, `blacklist` — and are generated on first launch. Edit either by hand and run `/alaloot reload` to apply the change without restarting.

On NeoForge the settings are also editable in-game: **Mods → Ala Loot → Settings**. Fabric has no loader-provided config screen, so use the file or the commands there.

## Installation

1. Install [NeoForge 26.2.0.67](https://neoforged.net) or [Fabric Loader 0.19.3](https://fabricmc.net) for Minecraft 26.2. On Fabric, also install [Fabric API](https://modrinth.com/mod/fabric-api).
2. Download the jar matching your loader from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/alaloot):
   - `alaloot-neoforge-26.2-<version>.jar`
   - `alaloot-fabric-26.2-<version>.jar`
3. Drop it into `.minecraft/mods/` (client) or `<server>/mods/` (server).
4. Launch.

Installing the wrong jar for your loader will simply not load — the two are not interchangeable.

## Building from source

Requires JDK 25.

```bash
git clone https://github.com/Ma3auka/AlaLoot.git
cd AlaLoot
./gradlew build
```

Output:

```
fabric/build/libs/alaloot-fabric-26.2-<version>.jar
neoforge/build/libs/alaloot-neoforge-26.2-<version>.jar
```

To run either loader in a development client: `./gradlew :fabric:runClient` or `./gradlew :neoforge:runClient`.

### Project layout

| Module | Contents |
|---|---|
| `common/` | All gameplay. Compiled against plain Minecraft, so no loader API can reach it by accident. |
| `fabric/` | Entry point, config storage, and the two mixins that stand in for the drop events Fabric has no API for. |
| `neoforge/` | Entry point, config storage, and the config screen. |

## Issues / contributing

Bug reports and feature requests: [GitHub Issues](../../issues). Pull requests welcome — please target `main` and describe the change.

## License

[MIT](LICENSE) © Artem Pavelko (Ma3auka).
