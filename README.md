# NeroArcade

> Part of the Neroland sci-fi Minecraft mod family, built on **Neroland Core**.

**Version `0.11.0`.** Player documentation is in the [wiki](wiki/Home.md); what each release added is in the
[changelog](CHANGELOG.md).

NeroArcade is a mini-game construction kit. Players build a game from **module chips** at a **Game Bench**, save it
to a **Cartridge**, and play it on an **Arcade Cabinet** whose screen everyone nearby can watch. Cartridges are data,
not code: they can be copied, published, downloaded and remixed. Cabinets joined by a **Link Bus** play versus and
co-op on one server-side simulation.

Minecraft 1.20.5 on NeoForge requires loader 20.5.21-beta.

## What it does

- **Module contract** (`module`, `module.hook`, `module.pack`). Ten fixed slots — ARENA, PAWN, RULE, HAZARD,
  PICKUP, CONTROL, PACE, MODIFIER, MULTIPLAYER, THEME — one chip each, up to three in HAZARD and PICKUP. A chip is a
  Java class with typed settings (whole numbers, switches, choices) and pure hooks; 43 chips ship, seven of them the
  empty-slot defaults. A new chip never needs a change to the contract or the runtime. See
  [Modules](wiki/Modules.md).
- **Game definitions** (`game`). `GameDef` is a cartridge: id (16 base32 characters), title, slots and settings,
  lineage, revision, author id and opt-in credit. One fail-closed `CartridgeValidator` (8 KiB NBT, 12 KiB JSON on
  import; unknown chips refused, never dropped) runs on every path that accepts a cartridge.
- **Deterministic runtime** (`runtime`, `runtime.net`). A fixed 20 Hz step, integer-only state, entities sorted by
  id, a SplitMix64 stream per match, a fixed hook order and an FNV-1a state hash. A match is reproducible from
  `(GameDef, seed, inputLog)`; the test suite replays every example cartridge to a pinned hash on every cell.
  Seated players and spectators receive keyframe/delta snapshots (10 Hz, a keyframe every 2 s, capped in bytes);
  clients interpolate and predict only their own pawn.
- **Blocks and items** (`block`, `item`, `cabinet`, `bench`, `duplicator`, `exchange`, `bus`). Arcade Cabinet
  (1 × 2), Game Bench, Cartridge Duplicator, Arcade Exchange, Link Bus, Link Cable, Marquee Screen,
  Holo-Projector, Arena Pad, Tournament Desk and the three Champion's Cups; Cartridge,
  Blank Cartridge, Blank Module Chip and one Module Chip item for every chip. A solo cabinet is a bus of one; a bus of up
  to four cabinets runs one `MatchHost` on the cabinet holding the cartridge, with sticky host and seat assignment.
- **Holo-Arena** (`arena`, `bus`, `client.render`). The Holo-Projector draws its bus's match on the floor, one block for
  each cell, and an Arena Pad turns walking into the same input bits a cabinet sends. No block is changed. See
  [Holo-Arena](wiki/Holo-Arena.md).
- **Tournaments** (`tournament`). A Tournament Desk runs sign-up, a knockout or a score attack, and the prizes for one
  bus, in memory only. See [Tournaments](wiki/Tournaments.md).
- **Leaderboards** (`board`). A top ten and personal bests per cartridge id, written only by `MatchHost.finish`,
  capped, expiring (90 days; personal bests 365) and naming a player only with consent.
- **Sharing** (`duplicator`, `exchange`). Copy at the Duplicator; publish, unpublish, download, heart and fetch
  drafts at the Exchange (200 listings, 16 per author, no eviction). A remix is a bench save of someone else's game:
  new id, the original in the lineage.
- **Gallery** (`command`, `client.GalleryCapture`). `/neroarcade gallery [clear]` builds and removes a showcase hall
  of every chip running recorded demos; `/nsarcgallery capture` and `/nsarcber` are client tools for screenshots and
  the renderer budget. See [Gallery](wiki/Gallery.md).
- **Client** (`client.*`). 64 × 64 indexed screens drawn from palette-swapped sprite sheets (one shared pool of 24
  textures), culled block-entity renderers, the seated HUD, the bench, duplicator and Exchange screens, and the
  arcade key bindings.
- **Privacy** (`privacy`, `data`). Opt-in credit, `/neroarcade privacy export`, erasure through Neroland Core's
  shared hook across every store (with backup refresh), retention sweeps and kill switches. See
  [PRIVACY.md](PRIVACY.md).
- **NeroLink module** (`link`). Library, leaderboard, cabinets, events, wiki and tournament sections; `export_cartridge` and
  `import_cartridge` actions; "Record beaten" and download-digest notifications. See
  [USING-NEROLINK.md](USING-NEROLINK.md).
- **Progression and integrations** (`progression`, `compat`). Core milestones and threshold channels, an "Insert
  Coin" NeroQuests chapter as data, an optional NeroEconomy coin-op bridge, Core palette registration, and no-op
  seams for soundtracks and colony morale.

## Requirements

- **Minecraft** 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8 (also 1.21.7), 1.21.10 (also 1.21.9), 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3 or 26.4
  on **NeoForge**, **MinecraftForge** or **Fabric**.
- **Neroland Core 1.38.0** or newer (below 2.0). Every loader manifest floors it at the compiled version.
- **Minecraft 1.20.x** builds cover 1.20 through 1.20.6 on Fabric, 1.20 through 1.20.4 and
  1.20.6 on Forge, and 1.20.4 through 1.20.6 on NeoForge. Legacy NeoForge 1.20.1 uses the Forge jar.
- **Java 17** through Minecraft 1.20.4, **Java 21** for later 1.x builds, and **Java 25** for 26.x.

Optional, each detected at start-up; NeroArcade is complete without them:

| Mod | Minimum | What it adds |
| --- | --- | --- |
| NeroEconomy | 0.8.1 | Coin-op seats and paid downloads (`economy.coinOp`, off by default). |
| NeroLink | 1.0.0 (1.1.0 for rich notification text) | The companion-app module: library, leaderboards, export/import, notifications. |
| NeroQuests | — | Loads the "Insert Coin" chapter shipped as data. |

## Supported cells

60 cells, each a Stonecutter node `:<loader>:<mc>`, for `<loader>` in `neoforge`, `forge`, `fabric`:

| Line | Cells |
| --- | --- |
| 1.20.x | 1.20–1.20.6 (Fabric), 1.20–1.20.4 and 1.20.6 (Forge), 1.20.4–1.20.6 (NeoForge) |
| 1.21.x | `1.21.1`, `1.21.3`, `1.21.4`, `1.21.5`, `1.21.8` (runs on 1.21.7-1.21.8), `1.21.10` (runs on 1.21.9-1.21.10), `1.21.11` |
| 26.x | `26.1`, `26.1.1`, `26.1.2`, `26.2`, `26.3`, `26.4` |

## Layout

- `common/` — shared, loader-agnostic source spliced into every loader node; plain-JVM JUnit 5 tests in
  `common/src/test/` (with the example cartridges and pinned hashes in `common/src/test/resources/cartridges/`)
- `fabric/`, `forge/`, `neoforge/` — one branch per loader: entry points, network and platform implementations,
  manifest templates
- `stonecutter.gradle.kts` — the real root build script (Kotlin DSL, like `settings.gradle.kts` and each loader's
  `build.gradle.kts`); the root `build.gradle.kts` is a comment-only file kept for Dependabot
- `tools/` — `merge_lang.py` and the `lang/` fragments, asset generators and checks, `ecj.prefs`, the logo script
- `art/` — logo outputs and the store descriptions
- `wiki/` — the player wiki; published to the GitHub wiki and bundled into the jar for the companion app

[AGENTS.md](AGENTS.md) describes every package and the invariants a change must keep.

## Building

Build the per-node tasks. A plain `./gradlew build` is not the supported entry point (the root loader projects are
empty containers).

```sh
./gradlew :fabric:26.2:build          # one cell
./gradlew :neoforge:26.1.2:build :neoforge:26.2:build :neoforge:26.3:build \
          :forge:26.1.2:build :forge:26.2:build :forge:26.3:build \
          :fabric:26.1.2:build :fabric:26.2:build :fabric:26.3:build   # the 26.x cells
./gradlew :fabric:26.2:ecjCheck       # static analysis (Eclipse compiler, tools/ecj.prefs)
```

- Unit tests run in the three NeoForge nodes: `./gradlew :neoforge:26.2:test`.
- **Economy flag.** By default (`neroeconomy_compat=true` in `gradle.properties`) the coin-op bridge compiles
  against NeroEconomy. `-Pneroeconomy_compat=false` builds without the NeroEconomy artifact; the bridge, its service
  line and the optional manifest entry are left out. Both configurations must build. Dev clients load NeroEconomy
  only with `-PwithNeroEconomy`.
- Neroland Core resolves from `mavenLocal()` first, then GitHub Packages; see [USING-CORE.md](USING-CORE.md).
- Lang strings live in `tools/lang/*.en_us.json`; run `python tools/merge_lang.py` after editing one
  (`--check` verifies).
- Jars land in `<loader>/versions/<mc>/build/libs/`.

## Documentation

- [Wiki](wiki/Home.md) — playing, building games, sharing, multiplayer, commands, config, privacy
- [CHANGELOG.md](CHANGELOG.md) — releases, scope cuts, known gaps and placeholders
- [PRIVACY.md](PRIVACY.md) — the full privacy and telemetry disclosure
- [Support dumps](tools/DEBUG-DUMPS.md) — collecting and decrypting optional encrypted diagnostics
- [USING-CORE.md](USING-CORE.md) — how NeroArcade consumes Neroland Core
- [USING-NEROLINK.md](USING-NEROLINK.md) — the companion-app module: sections, actions, events
- [AGENTS.md](AGENTS.md) — layout, invariants and conventions for contributors

## License

All Rights Reserved; modpacks are allowed. See [LICENSE](LICENSE).
