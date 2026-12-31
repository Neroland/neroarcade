# Changelog

All notable changes to **NeroArcade** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Fixed

- For contributors: `tools/launch.py`, which the Run, Debug and Server tasks use, also starts on Python 3.8.

## [0.12.0] - 2026-12-28

### Changed

- Block textures have new, slightly brighter shading. Every block keeps its own colours.
- Glowing parts and the Arcade Exchange screen are unchanged.
- Requires Neroland Core 1.39.2.
- For contributors: block textures are finished by `tools/neroland_style.py` (`--check`).

## [0.11.1] - 2026-12-27

### Fixed

- A Link Bus Hub cabled to an Arcade Cabinet or an Arena Pad could crash the game on Fabric for Minecraft 1.21.11 and
  older.
- Crash reports about another mod's failed mixin are no longer sent as NeroArcade's.

### Changed

- Requires Neroland Core 1.39.1.
- Updated NeoForge for 26.4.1 to 26.4.1.7-beta, NeoForm for 26.1.2 to 26.1.2-2 and the Neroland convention plugins to
  0.6.3.
- For contributors: the Run, Debug and Server tasks in the workspace now build the Neroland mods they need before the game
  starts, through `tools/launch.py`, and the Fabric jars Gradle asks for whichever loader you start. They also cover
  Minecraft 26.4.1.

## [0.11.0] - 2026-12-25

### Added

- **Holo-Arena.** Set a **Holo-Projector** into a flat floor, cable it to a Link Bus, and the linked game is drawn on the
  floor around it in light, one block for each cell. It changes no blocks. A comparator reads the state of the match.
- **Arena Pad.** Stand on it to take a seat and play on foot: walk to steer, jump and sneak for the two actions. Pads and
  cabinets can share a match.
- **Tournament Desk.** Sign-up, bracket and prizes for one Link Bus: a knockout for 4 to 16 players in two-player versus
  games, or best of three runs in one-player games. It holds the cartridge and nine prize stacks.
- **Champion's Cup** in gold, silver and bronze for the first three places. It names the winner only with credit on, and
  sneak-use wipes the name.
- Optional prize pot with NeroEconomy, paid by the organiser to the winner. Off by default
  (`economy.tournamentPotMax`). `tournament.enabled` turns tournaments off.
- Two quests (Larger Than Life, Champion), three trophies (Larger Than Life, Champion, Undisputed) and a statistic for
  tournaments won. They are records only and lock nothing.
- A threshold channel for packs and other mods, `neroarcade:tournament_finished`.
- NeroLink: a section with the tournaments you signed up for (link schema 2). It never lists other players.
- The gallery has a Holo-Arena wing, and the exhibit in the demo world has an arena and a tournament corner.

### Changed

- A Link Bus takes up to 48 Link Cables instead of 16, so the cables can reach around an arena.
- Requires Neroland Core 1.38.0.
- Builds against NeroEconomy 0.15.0.

### Fixed

- The Marquee Screen's picture no longer hides the inner edge of its frame at larger sizes.
- The gallery's back walls no longer show gaps of sky.

## [0.10.0] - 2026-12-24

### Added

- A NeroArcade exhibit in Neroland Core's demo world (Singleplayer, Nero Mods Demo) on Minecraft 26.3 and newer: four
  linked cabinets under a Marquee Screen, three solo cabinets, a Game Bench with a game in its rack, a loaded Cartridge
  Duplicator and an Arcade Exchange with the sixteen example games, each with a short sign.

### Changed

- Requires Neroland Core 1.37.3.
- Builds against NeroEconomy 0.14.1.
- Updated the Neroland build plugins to 0.6.1.
- Updated NeoForge, Forge and Fabric API to their latest builds.
- Crash reports name two tags differently (mc_side and build), because Sentry reserves the old names.
- Rewritten store page description: shorter, current, with a first-hour guide.

### Fixed

- The creative inventory no longer crashes when a Forge client joins a server without NeroArcade.

## [0.9.0] - 2026-12-20

### Added

- Minecraft 26.4.1 on NeoForge, Fabric and Forge.

### Changed

- The Minecraft 26.4 builds now declare 26.4 only; 26.4.1 has its own builds.
- Requires Neroland Core 1.37.0.
- Updated NeoForge for 26.4 to 26.4.0.34-beta and Forge for 26.4 to 26.4-67.0.8.
- Updated the Neroland build plugins to 0.6.0.

## [0.8.6] - 2026-12-17

### Added

- Gallery images in `art/gallery/`, taken by the new `captureGallery` Gradle task (a Fabric 26.4 client game test that
  builds the gallery scene and saves 1920x1080 screenshots; see `art/gallery/README.md`).

### Fixed

- Fabric: leaving a world after an Arcade Cabinet screen was drawn no longer crashes the game.

### Changed

- Builds against Neroland Core 1.35.2, NeroEconomy 0.13.2. Neroland Core 1.35.2 or newer is now required.

## [0.8.5] - 2026-12-14

### Changed

- Build: Gradle 9.9.4 and the Neroland convention plugins 0.5.0 (Stonecutter 0.10.1, Fabric Loom 1.20.2,
  ForgeGradle 7.0.42).
- Dependencies: NeoForge 26.4.0.31-beta, Forge 26.2-65.1.8, Forge 26.4-67.0.4, Fabric API 0.155.5+26.1.2, Fabric API
  0.161.2+26.2, Fabric API 0.169.4+26.3, Fabric API 0.169.4+26.4, Neroland Core 1.35.1, NeroEconomy 0.13.1, Sentry
  8.68.0.
- CI: every GitHub Action now follows its latest major tag, so fixes and minor updates arrive without a change here.
- Tooling: markdownlint 0.42.2 for the local Gradle helper server.

## [0.8.4] - 2026-12-11

### Changed

- The Blank Chip is now called the **Blank Module Chip**, so its name no longer clashes with NeroCompanion's own
  Blank Chip. Only the English name changed: the item id, its recipes and the chip recipes that use it are the
  same, so existing items and worlds are unaffected. The wiki and store pages use the new name.
- Dependencies: Neroland Core 1.32.1.
- Build: the main development target is now Minecraft 26.4 (settings plugin 0.4.0); older lines are backports.

## [0.8.3] - 2026-12-11

### Fixed

- NeoForge 26.4: the game no longer crashes at startup on current NeoForge 26.4 builds. NeoForge renamed its HUD
  layer classes (gui layers became hud layers) during the 26.4 beta, and the arcade HUD (the seated player's score and controls overlay) was registered
  through the old name.

### Changed

- Dependencies: NeoForge 26.4.0.16-beta, Forge 26.4-67.0.2, NeroEconomy 0.12.1.

## [0.8.2] - 2026-12-10

### Fixed

- Minecraft 26.4: creating or loading a world no longer stops on "Preparing for world creation". Minecraft 26.4
  accepts only its own command argument types, and this mod's commands used Brigadier's text and number arguments,
  which crashed the command setup. They now use Neroland Core's `CommandArguments`, which picks the right type for
  each Minecraft version; the commands work as before.

### Changed

- Dependencies: Neroland Core 1.32.0, NeroEconomy 0.12.0.
- Store page: drop the out-of-date alpha and beta labels.
- Store page: the NeroLink app is out of beta, so the description now links to the app instead of the beta sign-up.

## [0.8.1] - 2026-12-10

### Fixed

- Crash reporting could crash the game: when another mod logged an error whose exception chain loops back on
  itself, the log listener followed the loop until the stack overflowed and the log call threw. It now walks each
  chain once, stops after 64 exceptions, and never lets its own failure reach the code that was logging.
- The check that skips other mods' mixin failures stops after 32 causes, so a looping cause chain cannot hang it.

### Changed

- Dependencies: Neroland Core 1.31.1.

## [0.8.0] - 2026-12-08

### Added

- Minecraft 26.4 on NeoForge, Fabric and Forge.
- The code is updated for the Minecraft 26.4 API (block sound sets, menu slot sections, the new screen, command permission and client registry calls).
- Create compatibility (data only): the Arcade Cabinet, Link Bus, Link Cable, Marquee Screen and Game Bench are in
  Create's `create:non_movable` block tag (`data/create/tags/block/non_movable.json`), so a Create contraption cannot
  move a block whose seat or bus membership is recorded by position. No dependency on Create; the tag is only read
  when Create is installed (Create for Minecraft 1.20.1 on Forge and Fabric, 1.21.1 on NeoForge). See the wiki page
  Create Compatibility.

### Changed

- Dependencies: Forge 26.4-67.0.0, NeoForge 26.4.0.4-beta, Fabric API 0.169.3+26.4, Neroland Core 1.31.0, Forge 26.2-65.1.7, Forge 26.3-66.1.11, JEI 29.54.0.123 (26.1.2), JEI 31.25.0.136
  (26.3), NeroEconomy 0.11.0, the Neroland convention plugins 0.3.0.

## [0.6.0] - 2026-12-04

### Added

- The Arcade Hall, a building for NeroColonies 1.0.0 or later: three levels (9 x 13, 13 x 13 and 17 x 13) of a
  Neroland Core hall with 4, 8 and 16 Arcade Cabinets placed empty, 1, 3 and 6 Marquee Screens, and at level III a
  linked row of four cabinets on a Link Bus with its cables under the floor. It has the `social` role and a building
  morale file that raises the colony's morale target by 2, 3 and 4 points. Data only, under
  `data/neroarcade/nerocolonies/`, generated by `tools/gen_colony_blueprints.py`; no new block, item or recipe, and
  no dependency on NeroColonies. See the wiki page Colony Arcade Hall.

## [0.5.2] - 2026-12-03

### Changed

- Build: the Gradle scripts use neroland-gradle 0.2.0. Maven Central dependencies are fetched through Google's
  mirror first, so release builds stall less often when Maven Central is slow (`-Pneroland.centralMirror=false`
  turns the mirror off).
- The GitHub wiki copy of each page now opens with a link to the same page on nerolandmc.net (wiki publish workflow only; the mod is unchanged).

## [0.5.1] - 2026-12-02

### Changed

- Build: the Gradle scripts now apply the shared Neroland convention plugins (`za.co.neroland.*`, neroland-gradle
  0.1.0) and keep only what NeroArcade does differently. The jars' contents are unchanged apart from the fixes
  below.

### Fixed

- Forge: the bundled Sentry is now the same version NeroArcade compiles against (8.64.0, was 8.45.0).
- Forge 1.20-1.20.4: the jar names its mixin config in the manifest and the config names its refmap, as on the
  other Neroland mods (the config declares no mixins yet).

## [0.5.0]

### Added

- Minecraft 1.21.3, 26.1 and 26.1.1 on Fabric, Forge and NeoForge.
- Minecraft 1.20.2 and 1.20.3 on NeoForge (20.2.93 and 20.3.8-beta).

### Fixed

- Build: a comment-only root `build.gradle.kts` is back so Dependabot's Gradle updates work again; Gradle never
  evaluates it.
- Build: the Fabric 1.21.x cells compile the optional NeroEconomy bridge again. The Kotlin DSL conversion had moved
  its dependency into the 26.x-only branch.

## [0.4.2]

### Changed

- Build: every Gradle script is now Kotlin DSL (`settings.gradle.kts`, `stonecutter.gradle.kts` and each
  loader's `build.gradle.kts`). The conversion is one to one: the jars, their contents and the build tasks
  are unchanged. The unused root `build.gradle` is gone.

## [0.4.1]

### Added

- Exact Minecraft 1.20 through 1.20.4 builds on Fabric and Forge, plus builds for 1.20.4 and
  1.20.5 on NeoForge. NeoForge 1.20.5 uses loader 20.5.21-beta.
- Pre-component cartridges and chips retain their data in item tags and use legacy recipe unlocks.

### Changed

- All builds use Neroland Core 1.24.0 and NeroEconomy 0.8.1. NeroEconomy remains optional.

## [0.4.0] - 2026-11-24

### Added

- Minecraft 1.20.5 on Fabric and 1.20.6 on Fabric, Forge and NeoForge. These builds
  require Neroland Core 1.23.0 and use NeroEconomy 0.7.0 for optional coin-op features.

### Fixed

- Module chip recipes now use the numeric model data required by Minecraft 1.21.1 and the
  1.20 builds. The Ring 24 recipe uses the matching chain item on each Minecraft version.

## [0.3.0] - 2026-11-22

### Added

- NeroArcade's data now appears in Neroland Core's player data export (`/neroland data exportme`). It is the same
  document as `/neroarcade privacy export`, built on request and never written to a file. Needs Neroland Core 1.20.1.

### Fixed

- Crash reports now go through NeroArcade's own Sentry client instead of the shared global one, so another mod
  starting Sentry can no longer silence NeroArcade's reports or have its own dropped.

## [0.2.5] - 2026-11-26

### Added

- New milestone `neroarcade:first_record`, opened for the player who sets a new top score on any board (a tie for the top score credits nobody).
- New milestone `neroarcade:insert_coin_complete`, opened when you complete the Insert Coin chapter finale. Unlike the finale's reward hook, it stays open, so trophies can read it later.
- New statistic **Arcade Matches Won** (`neroarcade:matches_won`): one for every credited win (never hot-seat). NeroTrophies uses it for win trophies.

## [0.2.4] - 2026-11-21

### Changed

- Transitioning to stable versions: the alpha/beta label is dropped from the version number, so this release is **0.2.4** (previously 0.2.4-beta.1). Nothing else changes with the version label.

- Hovering a gauge now shows what it is, how much, and the rate.

### Dependencies

- Updated Neroland Core from 1.17.0 to 1.17.6.
- Updated NeroEconomy from 0.5.0-beta.1 to 0.5.1-beta.1.
- Updated Fabric Loader from 0.19.5 to 0.20.1.
- Updated Fabric API (Minecraft 1.21.1) from 0.116.17+1.21.1 to 0.116.18+1.21.1.
- Updated Fabric API (Minecraft 26.3) from 0.162.0+26.3 to 0.166.2+26.3.
- Updated NeoForge (Minecraft 1.21.1) from 21.1.265 to 21.1.266.
- Updated NeoForge (Minecraft 26.1.2) from 26.1.2.116 to 26.1.2.126.
- Updated NeoForge (Minecraft 26.2) from 26.2.0.90 to 26.2.0.93.
- Updated NeoForge (Minecraft 26.3) from 26.3.0.76 to 26.3.0.103.
- Updated Forge (Minecraft 1.21.1) from 1.21.1-52.1.20 to 1.21.1-52.1.21.
- Updated Forge (Minecraft 1.21.11) from 1.21.11-61.2.4 to 1.21.11-61.2.5.
- Updated Forge (Minecraft 26.1.2) from 26.1.2-64.1.4 to 26.1.2-64.1.6.
- Updated Forge (Minecraft 26.2) from 26.2-65.1.4 to 26.2-65.1.6.
- Updated Forge (Minecraft 26.3) from 26.3-66.0.11 to 26.3-66.1.8.
- Updated JEI (Minecraft 26.1.2) from 29.47.0.109 to 29.53.0.115.
- Updated JEI (Minecraft 26.2) from 30.42.0.236 to 30.48.0.244.
- Updated JEI (Minecraft 26.3) from 31.12.0.65 to 31.17.0.113.
- Updated the EMI port for Minecraft 26.3 to build+62 on Fabric and NeoForge.
- Updated Stonecutter from 0.9.8 to 0.10.
- Updated the Gradle distribution from 9.8.1 to 9.9.1.
- Updated the Sentry Java SDK from 8.60.0 to 8.64.0.

## [0.2.4-beta.1] - 2026-11-14

### Fixed

- **Forge: a missing HUD overlay event can no longer crash the game on launch.** The arcade HUD layer is now
  registered from its own class, only when the running Forge build has the overlay event. If it does not, the
  arcade loads without its HUD and logs a warning to update Forge, instead of crashing while the mod is built.

## [0.2.3-beta.1] - 2026-11-06

### Fixed

- **Forge 1.21.1 crash on launch (`NoClassDefFoundError: AddGuiOverlayLayersEvent`).** The Forge jars accepted
  any Forge build of the same major, but the HUD layer uses an event Forge added in 52.1.2, so Forge 52.1.0 and
  52.1.1 crashed while constructing the mod. Each Forge jar now requires at least the Forge build it was compiled
  against (1.21.1: Forge 52.1.20 or later), so an older Forge shows a clear "update Forge" message instead.

## [0.2.2-beta.1] - 2026-11-04

### Added

- Added a debug command to inspect the internal state of the Game Bench and cartridges.

## [0.2.1-beta.1] - 2026-10-31

### Changed

- Release uploads now target CurseForge and GitHub Releases only.
- Removed automatic project description and gallery uploads.
- Renamed the website overview source to `art/description.md` and refreshed public documentation links.

## [0.2.0-beta.1] - 2026-10-30

Adds Minecraft 1.21.x builds next to the 26.x ones and fixes a Game Bench click on 26.3. Existing worlds and
cartridges load unchanged. **Now requires Neroland Core 1.17.0 or later** (was 1.15.0).

### Added

- **Minecraft 1.21.x builds.** NeroArcade now also builds for Minecraft 1.21.1, 1.21.4, 1.21.5, 1.21.8 (also
  runs on 1.21.7), 1.21.10 (also runs on 1.21.9) and 1.21.11, on NeoForge, Fabric and Forge, next to the 26.1.2,
  26.2 and 26.3 jars. The 1.21.x jars need Java 21. The whole kit is there on every version: the Game Bench,
  cartridges, Arcade Cabinets and linked play, the Link Bus and Marquee Screen, the Cartridge Duplicator, the
  Arcade Exchange, leaderboards, coin-op play with NeroEconomy, the NeroLink module and the player-data erase
  and export tools. The 1.21.x builds have not been tested in a live game yet.

### Changed

- Now requires Neroland Core 1.17.0 or later, the first Core release with Minecraft 1.21.x builds. This applies
  to every build, 26.x included.
- The optional NeroEconomy support now expects NeroEconomy 0.5.0-beta.1 or later (was 0.4.0-beta.1).

### Fixed

- On Minecraft 26.3, left clicks on the Game Bench's module property controls work again (right-click still steps a choice backwards).

## [0.1.0-beta.1] - 2026-10-24

The first build with gameplay: a mini-game construction kit. Players build a game from module chips at a Game
Bench, save it to a cartridge, play it on an Arcade Cabinet, link cabinets for versus and co-op, and copy, publish,
download and remix each other's games. Requires **Neroland Core 1.15.0** or newer (below 2.0) and Java 25.
NeroEconomy (0.4.0-beta.1 or newer) and the NeroLink bridge are optional.

This build is feature-complete and has passed its automated tests (740) on all nine cells; it has **not yet been
verified in a live game**. The scope cuts, known gaps and placeholders are listed at the end of this entry. The
stage-by-stage development record is kept in `BUILD-HISTORY.md`.

### Added

- **Ten-slot games.** A game is ten fixed slots — Arena, Pawn, Rule, Hazard, Pickup, Control, Pace, Modifier,
  Multiplayer and Theme — each filled by one **module chip** (Hazard and Pickup take up to three). An empty slot
  uses its documented default (Grid 16, Cursor, Survive 60 s, Four-way, Steady, Solo, Neon Void; no hazard, pickup
  or modifier). Every chip has plain-language settings (whole numbers, switches and choices only).
- **43 module chips**: 4 arenas, 6 pawns, 5 rules, 5 hazards, 4 pickups, 4 controls, 3 paces, 4 modifiers,
  4 multiplayer shapes and 4 themes. Each is crafted from a Blank Chip, its slot's reagent and (for all but the
  defaults) one more item; chips are templates and are never used up. Every chip has original sprites and a
  description, and appears in the gallery.
- **Game Bench** ("Build your game"): ten rack rows that say what each chip does with its live values, a settings
  panel per chip, a title box (chat-filtered, 32 characters), grey warnings for odd combinations, a live preview,
  TEST PLAY on the bench itself, SAVE TO CARTRIDGE and LOAD. Every disabled button says why. While someone edits,
  the bench shows a hovering holo-rack of the ten chips.
- **Cartridges.** A cartridge is a game definition, never code: an id, a title, the chips and their settings, a
  lineage of the games it was remixed from, and a revision. At most 8 KiB, checked by one fail-closed validator on
  every insert, copy, publish, download and import. A cartridge that uses a chip this server does not have reads
  "UNREADABLE HERE" with the reason; it is kept, never dropped.
- **Arcade Cabinet.** Insert a cartridge and use the cabinet with an empty hand to play. The game runs on the
  server — a fixed 20-step-a-second simulation with whole-number state, a seeded random stream and a replay of
  every match — and every player nearby watches the same 64 × 64 screen. The seated player gets a HUD (rule, score,
  timer, key legend, countdown, results card with NEW BEST) and arcade controls (pad W A S D, A Space, B Left
  Shift, aim on the arrow keys; Esc leaves the seat). An idle cabinet plays an attract loop; a cabinet with
  nobody near sleeps and frees its slot.
- **Link Bus, Link Cable and Marquee Screen.** Up to four cabinets on up to 16 cables play one game: the cabinet
  holding the cartridge runs it, the others are extra seats. Versus, co-op (shared or own lives) and hot-seat Turns
  for 2–4 players; a game with fewer players than seats starts ten seconds after everyone present is ready (the
  lobby counts it down), so a Versus game with one player brings in the computer opponent and a Co-op game with
  one player is played solo. A Marquee Screen (sizes 1–4) shows the bus's game with every score and rolls the top
  ten between games.
- **Leaderboards.** Every cartridge id has a top-ten board, and every player a personal best on it. Copies and
  downloads share the board; a remix starts its own. Only the match host writes a row, once per finished match.
  `/neroarcade top` shows the board of the cartridge in your hand or the cabinet you look at.
- **Sharing.** The **Cartridge Duplicator** copies a cartridge onto a Blank Cartridge (same game, same board, same
  credit). The **Arcade Exchange** lists every game published on the server (most hearted first, title, genre
  words, the ten slots, hearts and plays): publish, unpublish your own, download onto a Blank, give a heart, and
  fetch drafts sent from the companion app. **Remix** is a save from a bench loaded with someone else's game: the
  new cartridge gets a new id and remembers the original in its lineage.
- **Sixteen example games** (Paddle Duel, Serpent Garden, Stack Nine, Drone Maze, Lane Hopper, Hot-Seat Orbs,
  Tandem Sweep, Vault Run, Gunner Ring, Shrink Island, Mirror Pulse, Float Lane, Four-Way Rally, Crate Catch,
  Blind Tube, Stack Duel) that between them use every chip, each with a recorded attract demo.
- **Gallery.** `/neroarcade gallery [clear]` (operator, creative) builds a lit showcase hall — one cabinet per chip,
  a workshop dais stocked with the sixteen example games, and a four-cabinet link row under a Marquee Screen — and
  puts back exactly what it changed. `/nsarcgallery capture [time]` shoots the gallery screenshots;
  `/nsarcber [reset]` prints the renderer cost per frame.
- **NeroLink companion app module** `neroarcade`: your library, leaderboards by cartridge id, the cabinet you sit
  at (a label, never a coordinate), your recent events and the wiki; export a game as a file and import one into
  your own Exchange drafts; a "Record beaten" notification that names only the game and your new rank, and a daily
  "Cartridge downloaded" digest. Off in the app until the player turns the Arcade category on.
- **Progression.** Milestones `neroarcade:first_cartridge`, `first_published` and `first_versus_win`; world
  channels `neroarcade:match_won`, `cartridge_published` and `record_set` (scoped to a game or the Exchange, never a
  player); an "Insert Coin" quest chapter for NeroQuests shipped as data (ten quests).
- **Integrations.** Optional coin-op seats and paid downloads through NeroEconomy (`economy.coinOp`, off by
  default); theme colours registered with Neroland Core's palette; Neroland Core item highlights; quiet seams for
  tournaments, soundtracks and colony morale that do nothing until those mods offer an API.
- **Commands.** `/neroarcade cartridge inspect`, `/neroarcade top`, `/neroarcade privacy credit [on|off]`,
  `/neroarcade privacy export`, `/neroarcade gallery [clear]`, `/neroarcade admin awake`,
  `/neroarcade admin unseat <player>`, `/neroarcade admin unpublish <player>`; client `/nsarcgallery capture [time]`
  and `/nsarcber [reset]`.
- **Assets.** Seven blocks with original models, 16 × 16 textures, four screen palettes and 23 synthesised sounds;
  recipes for every block, blank and chip; loot tables; the wiki bundled into the jar for the companion app.

### Changed

- **New logo and mod icon:** the family core-prism now plays on a neon arcade cabinet, with a pixel-font wordmark.
  The store pages are rewritten to match the other Neroland mods.
- The mod version moves from the `0.0.1-alpha.1` scaffold to `0.1.0-beta.1`. Neroland Core is pinned at 1.15.0 and
  every loader manifest floors it there.
- **Leaderboards belong to a cartridge id**, not to a game's lineage: a remix with easier rules can no longer post
  onto the original's board. A board saved by an earlier development build under its lineage root loads as the
  board of that id.
- **Personal bests expire** a year after they were set (`privacy.personalBestRetentionDays`, default and hard cap
  365; beating the best restarts the clock). Top-ten rows keep their 90-day default.
- Rules of play settled during review: a 20-tick respawn shield; hidden things never collide; a pawn's shots vanish
  with it; the Runner's landing locks its next hop for four ticks; the Laser Sweep starts far from every player and
  carries a moving gap; the computer player steers every tick and never steps into the void.

### Fixed

- **Worlds load on every Minecraft 26.x line.** The Ring 24 arena chip's recipe asked for `minecraft:chain`, an
  item Minecraft has since renamed `minecraft:iron_chain`. One unreadable recipe stops the whole recipe list
  loading, so creating or opening a world hung on "Preparing world creation". The recipe now uses the iron chain.

Found and fixed by the design, compliance and security reviews before release:

- SAVE can no longer take over another builder's cartridge id or give two cartridges the same id.
- A running Link Bus keeps its host and every seat when a block changes nearby or the server restarts; nobody can
  push a cartridge into a linked or occupied cabinet, and only a seated player (or an operator) can take the host's
  cartridge out while anyone sits on the bus.
- Two players at one Exchange kiosk can no longer take each other's cartridges (the tray is each viewer's own).
- A player whose data is erased in the middle of a match is never written back as a score.
- Closing the Game Bench always stops its test play; a re-inserted chip keeps its settings.

Fixed — final review:

- **A chip that throws on the server no longer takes the server down.** The match ends abandoned (nothing is
  written to a leaderboard), the players see "This game stopped with an error; the cartridge may use a combination
  this server cannot run.", and the server log names only the error type and the chips. The cabinet does not try
  again until someone presses START.
- **A Stacker piece hard-dropped into an empty column on a board that wraps top to bottom** (the Wrap-around
  modifier on the vertical axis) no longer falls forever and freezes the server; after one full lap it locks where
  it is. Found by a new test that plays every arena and pawn with stacked chips at their extreme settings.
- **A linked game no longer waits forever** when fewer players than the game's seats are ready: two friends on a
  four-cabinet bus can play a four-seat Versus game, and one player can play a Co-op game.
- The gallery's showcase listings no longer count towards the "games published" quests.
- The Fabric manifest asks for Java 25, the version the mod is built for.
- The two cabinet power settings were removed (see "Not in this release").

### Security

- Everything that decides a game runs on the server. Input is accepted only from the player who holds the seat,
  for the current match, at most 30 packets a second (excess is dropped, never a kick). Display cabinets cannot
  affect the host.
- Leaderboards are written by one path only: the match host, once per finished match, never for an abandoned or
  hot-seat match.
- Cartridges are data and fail closed: an unknown chip, an over-budget setting, a cartridge over 8 KiB (12 KiB as an
  imported file) or a lineage over eight entries is refused, never repaired.
- Companion-app imports keep a cartridge id only when it is the requester's own draft or listing; any other id
  becomes a remix with a fresh id and its own board. Export requires the cartridge id. Both actions are rate-limited
  and idempotent, and can each be switched off.
- Publishing replaces an existing listing only for its author or an operator; one player may list at most 16 games
  (`privacy.listingsPerAuthor`); `/neroarcade admin unpublish <player>` removes everything one player listed.

### Privacy

- **Credit is opt-in** (`/neroarcade privacy credit on|off`, off by default). Without it a player is "Anonymous
  builder" on games and "Anonymous" on boards; turning it off strips the name from every board, listing, draft and
  loaded bench on the server.
- Cabinets and benches never send a builder's id or credit to bystanders. Seats and matches are memory only; no play
  history is kept.
- **Retention:** top-ten rows 90 days and personal bests 365 days (both hard-capped at 365), imported drafts
  30 days, export files 7 days.
- **Export:** `/neroarcade privacy export` writes everything NeroArcade holds about you to one file in the world
  folder (once a minute).
- **Erasure:** Neroland Core's `/neroland data eraseme` (and the operator's `erase`) reaches every NeroArcade store —
  boards, bests, credit, Exchange listings and hearts, drafts, loaded benches, seats, the export file and the
  companion-app data — and refreshes each store's backup. Cartridges that are already items keep what they carry.
- **Notifications** carry a game title and a rank or a count, never who or where. `pushNotifications.enabled=false`
  publishes nothing to the NeroLink bridge.
- **Anonymous crash reports** for errors in NeroArcade's own code (Sentry, EU servers; no names, UUIDs, IPs or
  world data; at most 10 per session). On by default; opt out with `telemetryEnabled=false` in
  `config/neroarcade.properties`. `PRIVACY.md` is the full disclosure.

### Not in this release (scope cuts)

- **0.2.0:** the Holo-Arena (playing a game out at world scale), tournaments, a cross-server
  exchange, NeroNotes soundtrack chips and sprite editors. Tournaments and soundtracks have quiet seams only.
- The companion app's **"Challenge a friend"** action: there is no way yet for both players to agree to it.
- **Coin-op is built but disabled by default** (`economy.coinOp=false`); it needs NeroEconomy and an operator who
  turns it on.
- **Hiding the vanilla hotbar and crosshair** while a player is seated.
- **Turns across a Link Bus.** A Turns game is hot-seat at the cabinet holding the cartridge, and is never recorded
  on a leaderboard.
- **More than four seats** on one game or one bus.
- **The Marquee multiblock.** The Marquee Screen is one block that scales its picture from 1 to 4.
- **Per-axis wrap set by an arena.** Ring 24 always wraps left to right; the Wrap-around modifier chooses its axes.
- Theme variants (Neon Void's "Variant" setting was removed until they exist); the cartridge item's per-game glyph
  is decorative.
- Global or cross-server leaderboards; a record of which games a player played.
- **Cabinet power:** cabinets and the duplicator do not draw Core energy in this version, and there is no power
  setting; the NO POWER state exists for a later release.

### Known gaps in this build

- **Runtime verification is pending**: the screens, the gallery, linked play, the render budget and the phone
  notifications have been tested in code, not yet in a live game.
- A paddle that does not move returns a ball that comes off a corner along the same diagonal, so a Paddle Duel
  between two idle players can stall until the match's time limit.
- Recipe-book entries unlock when you first hold one of a recipe's ingredients.
- Hearts are deduplicated per server session, and an Exchange listing's play count can rise again when a cartridge
  is taken out and put back in. Both are signals, not scores.
- Erasure cannot reach cartridges that are already items, or a Game Bench in an unloaded chunk; `PRIVACY.md` says
  so.
- Rich notification text needs NeroLink 1.1.0 or newer (older bridges show a generic "events update"). With
  `pushNotifications.enabled=false`, a NeroLink 1.x bridge may still announce the stored record alert with a
  generic "alerts update" that names nothing.
- The gallery capture and `/nsarcber` messages are English only.

### Placeholders

- **"Insert Coin"** is the quest chapter's working title.
- The quest pack has not yet been registered in NeroQuests' own sibling-pack test; that registration happens in the
  NeroQuests repository.
