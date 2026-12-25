# NeroArcade Wiki

Player- and server-owner documentation for **NeroArcade**, part of the Neroland mod family. Built on
**Neroland Core**.

Fabric supports Minecraft 1.20 through 1.20.6. Forge supports 1.20 through 1.20.4 and 1.20.6.
NeoForge supports 1.20.2 through 1.20.6. Legacy NeoForge 1.20.1 uses the Forge jar. Use Neroland
Core 1.38.0 or newer (below 2.0), Java 17 through 1.20.4, and Java 21 for 1.20.5 and 1.20.6. Minecraft 26.4 is
supported on NeoForge, Fabric and Forge.

NeroArcade lets you make mini games inside Minecraft and play them with friends. A game is built from **module
chips**: ten slots, each deciding one thing — the board, what you steer, how you win, what threatens you, what you
collect, the controls, the speed, one twist, how many play, and the look. Put the chips in a **Game Bench**, try the
game, and save it to a **Cartridge**. Slide the cartridge into an **Arcade Cabinet** and play; everyone nearby can
watch the screen. Swap one chip and you have a different game.

Cartridges hold a game, not a program, so they are safe to share: copy them at a **Cartridge Duplicator**, publish
and download them at an **Arcade Exchange**, and remix someone else's game at your own bench. Join cabinets with a
**Link Bus** to play versus or co-op, and watch the scores on a **Marquee Screen**. Set a **Holo-Projector** into the
floor to play a game on foot, and run a tournament with prizes at a **Tournament Desk**.

![A Holo-Arena](https://raw.githubusercontent.com/Neroland/neroarcade/main/art/gallery/neroarcade_gallery_10_holo_arena.png)

> **Version `0.11.0`.** What each release added is in the
> [changelog](https://github.com/Neroland/neroarcade/blob/main/CHANGELOG.md).

Minecraft 1.20.5 on NeoForge requires loader 20.5.21-beta.

## Contents

### Playing

- [Getting Started](Getting-Started.md) — bench, chip, cartridge, cabinet in five steps
- [Modules](Modules.md) — the ten slots and every chip, with its settings and recipe
- [Building a Game](Building-a-Game.md) — three worked recipes from the example games
- [Cartridges and Sharing](Cartridges-and-Sharing.md) — save, copy, publish, download, remix, and credit
- [Multiplayer and the Link Bus](Multiplayer-and-the-Link-Bus.md) — linked cabinets, versus, co-op, turns
- [Holo-Arena](Holo-Arena.md) — a game drawn on the floor, one block for each cell, played on foot
- [Tournaments](Tournaments.md) — sign-up, bracket, prizes and the Champion's Cup
- [Leaderboards](Leaderboards.md) — top tens, personal bests, and who is named
- [Demo World](Demo-World.md) — walk through a ready-built, playable arcade from the Singleplayer menu
- [Gallery](Gallery.md) — the showcase hall and the screenshot tool
- [Colony Arcade Hall](Colony-Arcade-Hall.md) — the Arcade Hall a NeroColonies colony can build, and its morale bonus
- [Create Compatibility](Create-Compatibility.md) — which blocks Create's contraptions leave in place, and why

### Reference

- [Commands](Commands.md) — every `/neroarcade` command and the two client commands
- [Config](Config.md) — every setting in `config/neroarcade.properties`
- [Privacy](Privacy.md) — what a server keeps about you, credit, export and erasure
- [NeroLink](NeroLink.md) — the companion app: your library, boards, notifications, export and import

## What is not in this version

No cross-server exchange, soundtrack chips or sprite editors yet; no "challenge a friend" in the app; no turn-taking across linked cabinets; at most four players in
one game. Coin-op play with NeroEconomy is built but switched off by default. The full list is in the mod's
changelog.

## See also

- [Source code, build instructions, changelog and privacy notice](https://github.com/Neroland/neroarcade)
